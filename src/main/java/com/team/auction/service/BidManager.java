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
import com.team.auction.persistence.db.DatabaseConnection;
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
  private static final int MAX_AUTO_BID_ROUNDS = 100;

  private static BidManager instance;
  private BidTransactionDao bidDao = new InMemoryBidTransactionDao();
  private AutoBidDao autoBidDao = new InMemoryAutoBidDao();
  private final ConcurrentMap<String, Object> auctionBidLocks = new ConcurrentHashMap<>();
  private final ConcurrentMap<String, BidTransaction> latestValidBids = new ConcurrentHashMap<>();
  private final ConcurrentMap<String, BigDecimal> autoBidSteps = new ConcurrentHashMap<>();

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

  /** Đăng ký hoặc cập nhật cấu hình đặt giá tự động cho người dùng với bước nhảy mặc định. */
  public AutoBid setAutoBid(String auctionId, String bidderId, BigDecimal maxAmount) {
    return setAutoBid(auctionId, bidderId, maxAmount, null);
  }

  /**
   * Mục tiêu: Đăng ký hoặc cập nhật cấu hình đặt giá tự động kèm bước nhảy tùy chọn.
   * Lý do: Hỗ trợ Client truyền step >= minBidStep và giảm số lượt nhảy không cần thiết.
   * Triển khai: Validate trạng thái phiên/người dùng/step, lưu AutoBid và kích hoạt giải quyết cạnh tranh ngay.
   */
  public AutoBid setAutoBid(String auctionId, String bidderId, BigDecimal maxAmount, BigDecimal step) {
    if (auctionId == null || auctionId.isBlank()) {
      throw new AuctionException("Mã phiên đấu giá không được để trống");
    }
    if (bidderId == null || bidderId.isBlank()) {
      throw new AuctionException("Mã người đặt giá không được để trống");
    }
    if (maxAmount == null || maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new InvalidBidException("Mức giá tối đa phải lớn hơn 0");
    }
    if (step != null && step.compareTo(BigDecimal.ZERO) <= 0) {
      throw new InvalidBidException("Bước nhảy Auto-Bid phải lớn hơn 0");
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
    BigDecimal minBidStep;
    auction.getLock().lock();
    try {
      status = auction.getStatus();
      if (status != AuctionStatus.PENDING && status != AuctionStatus.RUNNING) {
        throw new AuctionClosedException("Phiên đấu giá đã kết thúc hoặc bị hủy");
      }
      minBidStep = effectiveMinBidStep(auction);
      if (auction.getTotalBids() == 0) {
        minRequired = auction.getStartingPrice();
      } else if (bidderId.equals(auction.getCurrentWinnerId())) {
        minRequired = auction.getCurrentPrice();
      } else {
        minRequired = auction.getCurrentPrice().add(minBidStep);
      }
    } finally {
      auction.getLock().unlock();
    }

    if (step != null && step.compareTo(minBidStep) < 0) {
      throw new InvalidBidException("Bước nhảy Auto-Bid tối thiểu là " + minBidStep);
    }
    if (maxAmount.compareTo(minRequired) < 0) {
      throw new InvalidBidException("Mức giá tối đa phải lớn hơn hoặc bằng " + minRequired);
    }

    AutoBid autoBid = new AutoBid(auctionId, bidderId, maxAmount);
    autoBidDao.save(autoBid);
    String stepKey = autoBidStepKey(auctionId, bidderId);
    if (step != null) {
      autoBidSteps.put(stepKey, step);
    } else {
      autoBidSteps.remove(stepKey);
    }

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
    autoBidSteps.remove(autoBidStepKey(auctionId, bidderId));
    autoBidDao.deactivate(auctionId, bidderId);
  }

  /** Mục tiêu: Hủy mọi Auto-Bid của người dùng. Lý do: Thực thi việc khóa tài khoản xuyên suốt các phiên. Triển khai: Giao bidderId cho AutoBidDao để tắt toàn bộ cấu hình. */
  public void cancelAllAutoBids(String bidderId) {
    if (bidderId != null && !bidderId.isBlank()) {
      String suffix = ":" + bidderId;
      autoBidSteps.keySet().removeIf(key -> key.endsWith(suffix));
    }
    autoBidDao.deactivateAllByBidder(bidderId);
  }

  /** Lấy bước nhảy tùy chỉnh của cấu hình Auto-Bid nếu có. */
  public BigDecimal getAutoBidStep(String auctionId, String bidderId) {
    if (auctionId == null || bidderId == null) {
      return null;
    }
    return autoBidSteps.get(autoBidStepKey(auctionId, bidderId));
  }

  /** Lấy danh sách lịch sử đặt giá của một phiên đấu giá. */
  public List<BidTransaction> getBidHistory(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    return bidDao.findByAuctionId(auctionId);
  }

  /** Đặt lại các DAO và bộ nhớ đệm về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.bidDao = new InMemoryBidTransactionDao();
    this.autoBidDao = new InMemoryAutoBidDao();
    this.auctionBidLocks.clear();
    this.latestValidBids.clear();
    this.autoBidSteps.clear();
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

    final Auction[] auctionHolder = new Auction[1];
    final LocalDateTime[] extendedEndTimeHolder = new LocalDateTime[1];
    BidTransaction transaction;

    Object bidLock = auctionBidLocks.computeIfAbsent(auctionId, ignored -> new Object());
    synchronized (bidLock) {
      transaction = DatabaseConnection.runInTransactionIfEnabled(() -> {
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
        boolean bidAccepted = false;
        BidTransaction createdTx;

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

          createdTx = auction.placeBid(bidderId, amount);
          bidAccepted = true;

          LocalDateTime endTime = auction.getEndTime();
          if (endTime != null) {
            long remainingSeconds = Duration.between(now, endTime).getSeconds();
            if (remainingSeconds <= AppConfig.SNIPING_THRESHOLD_SECONDS) {
              auction.extend(AppConfig.SNIPING_EXTENSION_SECONDS);
              extendedEndTimeHolder[0] = auction.getEndTime();
            }
          }

          if (reserveAmount.signum() > 0) {
            UserManager.getInstance().save(bidder);
          }
          AuctionManager.getInstance().save(auction);
          if (previousTotalBids > 0) {
            markPreviousBidOutbid(auctionId);
          }
          bidDao.save(createdTx);
          latestValidBids.put(auctionId, createdTx);
        } finally {
          auction.getLock().unlock();
          if (!bidAccepted && reserveAmount.signum() > 0) {
            bidder.release(reserveAmount);
          }
        }

        if (previousTotalBids > 0 && previousWinnerId != null && previousPrice != null
            && !previousWinnerId.equals(bidderId)) {
          final BigDecimal refundAmount = previousPrice;
          UserManager.getInstance().findById(previousWinnerId).ifPresent(prevWinner -> {
            prevWinner.release(refundAmount);
            UserManager.getInstance().save(prevWinner);
          });
        }

        auctionHolder[0] = auction;
        return createdTx;
      });
    }

    notifyBidPlaced(auctionHolder[0], transaction);
    if (extendedEndTimeHolder[0] != null) {
      notifyAuctionExtended(auctionHolder[0], extendedEndTimeHolder[0]);
    }
    return transaction;
  }

  /**
   * Mục tiêu: Giải quyết cạnh tranh Auto-Bid nhanh bằng phép tính nhảy trực tiếp.
   * Lý do: Tránh lặp hàng trăm vòng và phát hàng trăm gói BID_PLACED khi hai Auto-Bid cách xa giá hiện tại.
   * Triển khai: Tính số chu kỳ đối đầu đầy đủ theo bước nhảy của hai ứng viên dẫn đầu rồi chỉ thực thi các lượt chốt cuối.
   */
  private void processAutoBids(String auctionId) {
    for (int round = 0; round < MAX_AUTO_BID_ROUNDS; round++) {
      Optional<Auction> auctionOpt = AuctionManager.getInstance().findById(auctionId);
      if (auctionOpt.isEmpty()) {
        return;
      }
      Auction auction = auctionOpt.get();

      AuctionStatus status;
      BigDecimal currentPrice;
      BigDecimal minStep;
      BigDecimal nextRequiredBid;
      String currentWinnerId;
      int totalBids;
      LocalDateTime endTime;

      auction.getLock().lock();
      try {
        status = auction.getStatus();
        endTime = auction.getEndTime();
        currentWinnerId = auction.getCurrentWinnerId();
        currentPrice = auction.getCurrentPrice();
        totalBids = auction.getTotalBids();
        minStep = effectiveMinBidStep(auction);
        nextRequiredBid = totalBids == 0
            ? auction.getStartingPrice()
            : currentPrice.add(minStep);
      } finally {
        auction.getLock().unlock();
      }

      if (status != AuctionStatus.RUNNING
          || (endTime != null && !LocalDateTime.now().isBefore(endTime))) {
        return;
      }

      List<AutoBid> activeAutoBids = autoBidDao.findActiveByAuctionId(auctionId);
      if (activeAutoBids.isEmpty()) {
        return;
      }

      final String leaderId = currentWinnerId;
      final BigDecimal requiredBid = nextRequiredBid;
      Optional<AutoBid> challengerOpt = activeAutoBids.stream()
          .filter(ab -> !ab.getBidderId().equals(leaderId))
          .filter(ab -> !ab.getBidderId().equals(auction.getSellerId()))
          .filter(ab -> ab.getMaxAmount() != null && ab.getMaxAmount().compareTo(requiredBid) >= 0)
          .max(Comparator.comparing(AutoBid::getMaxAmount)
              .thenComparing(AutoBid::getCreatedAt, Comparator.reverseOrder()));

      if (challengerOpt.isEmpty()) {
        return;
      }

      AutoBid challenger = challengerOpt.get();
      Optional<AutoBid> leaderAutoOpt = leaderId == null
          ? Optional.empty()
          : activeAutoBids.stream()
              .filter(ab -> ab.getBidderId().equals(leaderId))
              .filter(ab -> !ab.getBidderId().equals(auction.getSellerId()))
              .findFirst();

      if (totalBids > 0 && leaderAutoOpt.isPresent()) {
        if (resolveAutoBidDuel(auctionId, currentPrice, minStep, challenger, leaderAutoOpt.get())) {
          continue;
        }
        return;
      }

      BigDecimal bidAmount = totalBids == 0
          ? requiredBid
          : computeAutoBidTarget(currentPrice, minStep,
              resolveAutoBidStep(auctionId, challenger.getBidderId(), minStep),
              challenger.getMaxAmount());
      if (bidAmount == null) {
        return;
      }
      if (!tryExecuteAutoBid(auctionId, challenger.getBidderId(), bidAmount)) {
        return;
      }
    }
  }

  /**
   * Mục tiêu: Tính trực tiếp điểm kết thúc khi người dẫn đầu hiện tại và ứng viên thách đấu đều bật Auto-Bid.
   * Lý do: Rút gọn hàng trăm bước nâng giá xen kẽ xuống tối đa 2 lượt bid thực tế và 2 gói broadcast.
   * Triển khai: Tính số chu kỳ đối đầu kFull theo tổng bước nhảy (sC + sL) dựa trên trần hợp lệ và số dư khả dụng.
   */
  private boolean resolveAutoBidDuel(String auctionId, BigDecimal currentPrice, BigDecimal minStep,
      AutoBid challenger, AutoBid leader) {
    BigDecimal challengerCap = effectiveAffordableMax(
        challenger.getBidderId(), challenger.getMaxAmount(), BigDecimal.ZERO);
    BigDecimal leaderCap = effectiveAffordableMax(
        leader.getBidderId(), leader.getMaxAmount(), currentPrice);

    BigDecimal minNext = currentPrice.add(minStep);
    if (challengerCap == null || challengerCap.compareTo(minNext) < 0) {
      deactivateAutoBid(auctionId, challenger.getBidderId());
      return true;
    }

    BigDecimal stepC = resolveAutoBidStep(auctionId, challenger.getBidderId(), minStep);
    BigDecimal stepL = resolveAutoBidStep(auctionId, leader.getBidderId(), minStep);
    BigDecimal cycleStep = stepC.add(stepL);

    BigDecimal jumpBase = currentPrice;
    if (leaderCap != null && leaderCap.compareTo(currentPrice.add(cycleStep)) >= 0
        && challengerCap.compareTo(currentPrice.add(stepC)) >= 0) {
      BigDecimal kChallenger = challengerCap.subtract(currentPrice).subtract(stepC)
          .divideToIntegralValue(cycleStep);
      BigDecimal kLeader = leaderCap.subtract(currentPrice)
          .divideToIntegralValue(cycleStep)
          .subtract(BigDecimal.ONE);
      BigDecimal kFull = kChallenger.min(kLeader);
      if (kFull.compareTo(BigDecimal.ZERO) > 0) {
        jumpBase = currentPrice.add(cycleStep.multiply(kFull));
      }
    }

    BigDecimal challengerBid = computeAutoBidTarget(jumpBase, minStep, stepC, challengerCap);
    if (challengerBid == null) {
      return false;
    }

    BigDecimal leaderResponse = leaderCap == null
        ? null
        : computeAutoBidTarget(challengerBid, minStep, stepL, leaderCap);

    if (leaderResponse == null) {
      if (jumpBase.compareTo(currentPrice) > 0) {
        if (!tryExecuteAutoBid(auctionId, leader.getBidderId(), jumpBase)) {
          return false;
        }
      }
      return tryExecuteAutoBid(auctionId, challenger.getBidderId(), challengerBid);
    }

    if (!tryExecuteAutoBid(auctionId, challenger.getBidderId(), challengerBid)) {
      return false;
    }
    return tryExecuteAutoBid(auctionId, leader.getBidderId(), leaderResponse);
  }

  /** Thực thi một lượt Auto-Bid và xử lý các ngoại lệ nghiệp vụ (tắt Auto-Bid nếu hết tiền/bị khóa). */
  private boolean tryExecuteAutoBid(String auctionId, String bidderId, BigDecimal amount) {
    try {
      executeSingleBid(auctionId, bidderId, amount);
      return true;
    } catch (InsufficientBalanceException | AuthenticationException e) {
      deactivateAutoBid(auctionId, bidderId);
      return true;
    } catch (AuctionClosedException e) {
      return false;
    } catch (InvalidBidException ignored) {
      // Giá phiên vừa thay đổi bởi luồng khác; tiếp tục vòng lặp để tính lại mức giá mới.
      return true;
    }
  }

  /** Hủy kích hoạt Auto-Bid và dọn bước nhảy tùy chỉnh tương ứng. */
  private void deactivateAutoBid(String auctionId, String bidderId) {
    autoBidSteps.remove(autoBidStepKey(auctionId, bidderId));
    autoBidDao.deactivate(auctionId, bidderId);
  }

  /** Tính mức giá Auto-Bid tiếp theo từ giá gốc, bước nhảy tối thiểu, bước nhảy tùy chọn và trần tối đa. */
  private static BigDecimal computeAutoBidTarget(BigDecimal basePrice, BigDecimal minStep,
      BigDecimal preferredStep, BigDecimal cap) {
    BigDecimal minRequired = basePrice.add(minStep);
    if (cap == null || cap.compareTo(minRequired) < 0) {
      return null;
    }
    BigDecimal target = basePrice.add(preferredStep);
    return target.compareTo(cap) > 0 ? cap : target;
  }

  /** Tính trần tối đa thực tế mà người dùng đủ số dư (và không bị khóa) có thể theo. */
  private BigDecimal effectiveAffordableMax(String bidderId, BigDecimal configuredMax,
      BigDecimal alreadyReserved) {
    if (configuredMax == null) {
      return null;
    }
    Optional<User> userOpt = UserManager.getInstance().findById(bidderId);
    if (userOpt.isEmpty() || userOpt.get().getStatus() == UserStatus.BANNED) {
      return null;
    }
    BigDecimal balance = userOpt.get().getBalance();
    BigDecimal totalBudget = (balance != null ? balance : BigDecimal.ZERO)
        .add(alreadyReserved != null ? alreadyReserved : BigDecimal.ZERO);
    return configuredMax.min(totalBudget);
  }

  /** Lấy bước nhảy hiệu lực của một Auto-Bid (không nhỏ hơn minBidStep của phiên). */
  private BigDecimal resolveAutoBidStep(String auctionId, String bidderId, BigDecimal minStep) {
    BigDecimal customStep = autoBidSteps.get(autoBidStepKey(auctionId, bidderId));
    if (customStep != null && customStep.compareTo(minStep) > 0) {
      return customStep;
    }
    return minStep;
  }

  /** Trả về bước nhảy tối thiểu dương của phiên đấu giá. */
  private static BigDecimal effectiveMinBidStep(Auction auction) {
    BigDecimal step = auction.getMinBidStep();
    return (step != null && step.compareTo(BigDecimal.ZERO) > 0) ? step : BigDecimal.ONE;
  }

  /** Tạo khóa tra cứu bước nhảy Auto-Bid theo cặp (auctionId, bidderId). */
  private static String autoBidStepKey(String auctionId, String bidderId) {
    return auctionId + ":" + bidderId;
  }

  /** Đánh dấu lượt đặt giá dẫn đầu trước đó của phiên thành OUTBID trong O(1) và đồng bộ xuống DAO. */
  private void markPreviousBidOutbid(String auctionId) {
    BidTransaction previous = latestValidBids.get(auctionId);
    if (previous != null) {
      if (previous.getStatus() == BidStatus.VALID) {
        previous.setStatus(BidStatus.OUTBID);
        bidDao.save(previous);
      }
      return;
    }
    bidDao.findLatestByAuctionId(auctionId).ifPresent(latest -> {
      if (latest.getStatus() == BidStatus.VALID) {
        latest.setStatus(BidStatus.OUTBID);
        bidDao.save(latest);
      }
    });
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
