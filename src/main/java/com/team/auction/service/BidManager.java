package com.team.auction.service;

import com.team.auction.config.AppConfig;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.BidStatus;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionClosedException;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.model.exception.InsufficientBalanceException;
import com.team.auction.model.exception.InvalidBidException;
import com.team.auction.model.exception.UserNotFoundException;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.persistence.dao.AutoBidDao;
import com.team.auction.persistence.dao.BidTransactionDao;
import com.team.auction.persistence.dao.InMemoryAutoBidDao;
import com.team.auction.persistence.dao.InMemoryBidTransactionDao;
import com.team.auction.util.AppLogger;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Mục tiêu: Singleton xử lý đặt giá thủ công, Auto-Bid và truy vấn lịch sử đặt giá.
 * Lý do: Tuân thủ thứ tự khóa L2 -> L1 -> L2 -> L3 để chống lost update và deadlock.
 * Triển khai: Dùng BidTransactionDao, AutoBidDao, UserManager và AuctionManager xử lý đặt giá,
 * Auto-Bid, Anti-Sniping, hoàn tiền người bị vượt giá và thông báo AuctionObserver.
 */
public final class BidManager {

  private static final Logger LOGGER = AppLogger.get(BidManager.class);
  private static final int MAX_AUTO_BID_ROUNDS = 1000;

  private static BidManager instance;
  private BidTransactionDao bidDao = new InMemoryBidTransactionDao();
  private AutoBidDao autoBidDao = new InMemoryAutoBidDao();
  private final ConcurrentMap<String, Object> auctionBidLocks = new ConcurrentHashMap<>();

  /** Khởi tạo riêng tư phục vụ mô hình Singleton. */
  private BidManager() {}

  /** Trả về thể hiện duy nhất của BidManager theo chuẩn Singleton an toàn luồng. */
  public static synchronized BidManager getInstance() {
    if (instance == null) {
      instance = new BidManager();
    }
    return instance;
  }

  /** Tiêm BidTransactionDao tùy chỉnh phục vụ kiểm thử hoặc thay đổi tầng lưu trữ. */
  public void setBidDao(BidTransactionDao bidDao) {
    this.bidDao = bidDao;
  }

  /** Tiêm AutoBidDao tùy chỉnh phục vụ kiểm thử hoặc thay đổi tầng lưu trữ. */
  public void setAutoBidDao(AutoBidDao autoBidDao) {
    this.autoBidDao = autoBidDao;
  }

  /** Thực hiện đặt giá thủ công theo đúng thứ tự khóa và kích hoạt Auto-Bid nếu có. */
  public BidTransaction placeBid(String auctionId, String bidderId, BigDecimal amount) {
    BidTransaction transaction = executeSingleBid(auctionId, bidderId, amount);
    processAutoBids(auctionId);
    return transaction;
  }

  /** Đăng ký hoặc cập nhật cấu hình đặt giá tự động cho người dùng. */
  public AutoBid setAutoBid(String auctionId, String bidderId, BigDecimal maxAmount) {
    if (auctionId == null || auctionId.isBlank()) {
      throw new AuctionException("Mã phiên đấu giá không được để trống");
    }
    if (bidderId == null || bidderId.isBlank()) {
      throw new AuctionException("Mã người đặt giá không được để trống");
    }
    if (maxAmount == null || maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new InvalidBidException("Mức giá tối đa phải lớn hơn 0");
    }

    Auction auction = AuctionManager.getInstance().findById(auctionId)
        .orElseThrow(() -> new AuctionException("Không tìm thấy phiên đấu giá: " + auctionId));
    User bidder = UserManager.getInstance().findById(bidderId)
        .orElseThrow(() -> new UserNotFoundException("Không tìm thấy người dùng: " + bidderId));

    if (bidder.getStatus() == UserStatus.BANNED) {
      throw new AuthenticationException("Tài khoản đã bị khóa");
    }
    if (bidderId.equals(auction.getSellerId())) {
      throw new InvalidBidException("Người bán không thể cài đặt Auto-Bid cho phiên của mình");
    }

    AuctionStatus status;
    BigDecimal minRequired;
    auction.getLock().lock();
    try {
      status = auction.getStatus();
      if (status != AuctionStatus.PENDING && status != AuctionStatus.RUNNING) {
        throw new AuctionClosedException("Phiên đấu giá đã kết thúc hoặc bị hủy");
      }
      if (auction.getTotalBids() == 0) {
        minRequired = auction.getStartingPrice();
      } else if (bidderId.equals(auction.getCurrentWinnerId())) {
        minRequired = auction.getCurrentPrice();
      } else {
        minRequired = auction.getCurrentPrice().add(auction.getMinBidStep());
      }
    } finally {
      auction.getLock().unlock();
    }

    if (maxAmount.compareTo(minRequired) < 0) {
      throw new InvalidBidException("Mức giá tối đa phải lớn hơn hoặc bằng " + minRequired);
    }

    AutoBid autoBid = new AutoBid(auctionId, bidderId, maxAmount);
    autoBidDao.save(autoBid);

    if (status == AuctionStatus.RUNNING) {
      processAutoBids(auctionId);
    }
    return autoBid;
  }

  /** Hủy cấu hình đặt giá tự động đang hoạt động của người dùng trong phiên. */
  public void cancelAutoBid(String auctionId, String bidderId) {
    if (auctionId == null || auctionId.isBlank()) {
      throw new AuctionException("Mã phiên đấu giá không được để trống");
    }
    if (bidderId == null || bidderId.isBlank()) {
      throw new AuctionException("Mã người đặt giá không được để trống");
    }
    autoBidDao.deactivate(auctionId, bidderId);
  }

  /** Mục tiêu: Hủy mọi Auto-Bid của người dùng. Lý do: Thực thi việc khóa tài khoản xuyên suốt các phiên. Triển khai: Giao bidderId cho AutoBidDao để tắt toàn bộ cấu hình. */
  public void cancelAllAutoBids(String bidderId) {
    autoBidDao.deactivateAllByBidder(bidderId);
  }

  /** Lấy danh sách lịch sử đặt giá của một phiên đấu giá. */
  public List<BidTransaction> getBidHistory(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    return bidDao.findByAuctionId(auctionId);
  }

  /** Đặt lại các DAO về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.bidDao = new InMemoryBidTransactionDao();
    this.autoBidDao = new InMemoryAutoBidDao();
  }

  /** Thực hiện một lượt đặt giá đơn lẻ theo thứ tự khóa L2 -> L1 -> L2 -> L3. */
  private BidTransaction executeSingleBid(String auctionId, String bidderId, BigDecimal amount) {
    if (auctionId == null || auctionId.isBlank()) {
      throw new AuctionException("Mã phiên đấu giá không được để trống");
    }
    if (bidderId == null || bidderId.isBlank()) {
      throw new AuctionException("Mã người đặt giá không được để trống");
    }
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new InvalidBidException("Giá đặt phải lớn hơn 0");
    }

    Auction auction = AuctionManager.getInstance().findById(auctionId)
        .orElseThrow(() -> new AuctionException("Không tìm thấy phiên đấu giá: " + auctionId));
    User bidder = UserManager.getInstance().findById(bidderId)
        .orElseThrow(() -> new UserNotFoundException("Không tìm thấy người dùng: " + bidderId));

    if (bidder.getStatus() == UserStatus.BANNED) {
      throw new AuthenticationException("Tài khoản đã bị khóa");
    }
    if (bidderId.equals(auction.getSellerId())) {
      throw new InvalidBidException("Người bán không thể tự đặt giá cho phiên của mình");
    }

    Object bidLock = auctionBidLocks.computeIfAbsent(auctionId, ignored -> new Object());
    synchronized (bidLock) {
    BigDecimal reserveAmount = amount;
    auction.getLock().lock();
    try {
      if (bidderId.equals(auction.getCurrentWinnerId())) {
        reserveAmount = amount.subtract(auction.getCurrentPrice()).max(BigDecimal.ZERO);
      }
    } finally {
      auction.getLock().unlock();
    }

    if (reserveAmount.signum() > 0 && !bidder.tryReserve(reserveAmount)) {
      throw new InsufficientBalanceException("Số dư tài khoản không đủ để đặt giá");
    }

    String previousWinnerId = null;
    BigDecimal previousPrice = null;
    int previousTotalBids = 0;
    BidTransaction transaction;
    LocalDateTime extendedEndTime = null;
    boolean bidAccepted = false;

    auction.getLock().lock();
    try {
      if (auction.getStatus() != AuctionStatus.RUNNING) {
        throw new AuctionClosedException("Phiên đấu giá không ở trạng thái đang diễn ra");
      }
      LocalDateTime now = LocalDateTime.now();
      if (auction.getEndTime() != null && !now.isBefore(auction.getEndTime())) {
        throw new AuctionClosedException("Phiên đấu giá đã hết thời gian");
      }

      previousWinnerId = auction.getCurrentWinnerId();
      previousPrice = auction.getCurrentPrice();
      previousTotalBids = auction.getTotalBids();

      transaction = auction.placeBid(bidderId, amount);
      bidAccepted = true;

      if (previousTotalBids > 0) {
        markPreviousBidsOutbid(auctionId);
      }
      bidDao.save(transaction);

      LocalDateTime endTime = auction.getEndTime();
      if (endTime != null) {
        long remainingSeconds = Duration.between(now, endTime).getSeconds();
        if (remainingSeconds <= AppConfig.SNIPING_THRESHOLD_SECONDS) {
          auction.extend(AppConfig.SNIPING_EXTENSION_SECONDS);
          extendedEndTime = auction.getEndTime();
        }
      }
    } finally {
      auction.getLock().unlock();
      if (!bidAccepted && reserveAmount.signum() > 0) {
        bidder.release(reserveAmount);
      }
    }

    if (previousTotalBids > 0 && previousWinnerId != null && previousPrice != null
        && !previousWinnerId.equals(bidderId)) {
      final BigDecimal refundAmount = previousPrice;
      UserManager.getInstance().findById(previousWinnerId)
          .ifPresent(prevWinner -> prevWinner.release(refundAmount));
    }

    notifyBidPlaced(auction, transaction);
    if (extendedEndTime != null) {
      notifyAuctionExtended(auction, extendedEndTime);
    }
    return transaction;
    }
  }

  /** Kích hoạt vòng lặp Auto-Bid nâng giá tự động cho tới khi không còn đối thủ hợp lệ. */
  private void processAutoBids(String auctionId) {
    Optional<Auction> auctionOpt = AuctionManager.getInstance().findById(auctionId);
    if (auctionOpt.isEmpty()) {
      return;
    }
    Auction auction = auctionOpt.get();

    for (int round = 0; round < MAX_AUTO_BID_ROUNDS; round++) {
      AuctionStatus status;
      BigDecimal nextRequiredBid;
      String currentWinnerId;
      LocalDateTime endTime;

      auction.getLock().lock();
      try {
        status = auction.getStatus();
        endTime = auction.getEndTime();
        currentWinnerId = auction.getCurrentWinnerId();
        nextRequiredBid = auction.getTotalBids() == 0
            ? auction.getStartingPrice()
            : auction.getCurrentPrice().add(auction.getMinBidStep());
      } finally {
        auction.getLock().unlock();
      }

      if (status != AuctionStatus.RUNNING
          || (endTime != null && !LocalDateTime.now().isBefore(endTime))) {
        return;
      }

      final String leaderId = currentWinnerId;
      final BigDecimal requiredBid = nextRequiredBid;
      Optional<AutoBid> candidateOpt = autoBidDao.findActiveByAuctionId(auctionId).stream()
          .filter(ab -> !ab.getBidderId().equals(leaderId))
          .filter(ab -> !ab.getBidderId().equals(auction.getSellerId()))
          .filter(ab -> ab.getMaxAmount() != null && ab.getMaxAmount().compareTo(requiredBid) >= 0)
          .max(Comparator.comparing(AutoBid::getMaxAmount)
              .thenComparing(AutoBid::getCreatedAt, Comparator.reverseOrder()));

      if (candidateOpt.isEmpty()) {
        return;
      }

      AutoBid candidate = candidateOpt.get();
      try {
        executeSingleBid(auctionId, candidate.getBidderId(), requiredBid);
      } catch (InsufficientBalanceException | AuthenticationException e) {
        autoBidDao.deactivate(auctionId, candidate.getBidderId());
      } catch (AuctionClosedException e) {
        return;
      } catch (InvalidBidException ignored) {
        // Giá phiên vừa thay đổi bởi luồng khác; tiếp tục vòng lặp để tính lại mức giá mới.
      }
    }
  }

  /** Đánh dấu các lượt đặt giá đang hợp lệ trước đó của phiên thành OUTBID. */
  private void markPreviousBidsOutbid(String auctionId) {
    for (BidTransaction existing : bidDao.findByAuctionId(auctionId)) {
      if (existing.getStatus() == BidStatus.VALID) {
        existing.setStatus(BidStatus.OUTBID);
      }
    }
  }

  /** Thông báo sự kiện có lượt đặt giá mới tới toàn bộ Observer sau khi đã nhả khóa. */
  private void notifyBidPlaced(Auction auction, BidTransaction bid) {
    for (AuctionObserver observer : AuctionManager.getInstance().getObservers()) {
      try {
        observer.onBidPlaced(auction, bid);
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Lỗi khi gửi thông báo onBidPlaced tới Observer", e);
      }
    }
  }

  /** Thông báo sự kiện gia hạn thời gian phiên (Anti-Sniping) tới toàn bộ Observer. */
  private void notifyAuctionExtended(Auction auction, LocalDateTime newEndTime) {
    for (AuctionObserver observer : AuctionManager.getInstance().getObservers()) {
      try {
        observer.onAuctionExtended(auction, newEndTime);
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Lỗi khi gửi thông báo onAuctionExtended tới Observer", e);
      }
    }
  }
}
