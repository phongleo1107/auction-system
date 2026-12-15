package com.team.auction.service;

import com.team.auction.config.AppConfig;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.exception.AuctionExisted;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.model.exception.IllegalAuctionStateException;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.persistence.dao.AuctionDao;
import com.team.auction.persistence.dao.InMemoryAuctionDao;
import com.team.auction.persistence.db.DatabaseConnection;
import com.team.auction.util.AppLogger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Mục tiêu: Singleton quản lý vòng đời phiên đấu giá, Anti-Sniping và thông báo Observer.
 * Lý do: Điều phối tạo phiên, lọc tìm kiếm, scheduler tự chuyển trạng thái và đóng phiên.
 * Triển khai: Dùng AuctionDao, danh sách AuctionObserver và ScheduledExecutorService theo thứ tự khóa L1 -> L2 -> Observer.
 */
public final class AuctionManager {

  /** Tỷ lệ phí phạt (40% giá khởi điểm) khi người thắng bỏ nhận hàng. */
  public static final BigDecimal FORFEIT_PENALTY_RATE = new BigDecimal("0.40");

  private static final Logger LOGGER = AppLogger.get(AuctionManager.class);
  private static AuctionManager instance;
  private AuctionDao auctionDao = new InMemoryAuctionDao(); 
  private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>(); // List an toàn đa luồng
  private final java.util.concurrent.ConcurrentMap<String, Object> itemAuctionLocks =
      new java.util.concurrent.ConcurrentHashMap<>();
  private ScheduledExecutorService lifecycleScheduler;

  /** Khởi tạo riêng tư phục vụ mô hình Singleton. */
  private AuctionManager() {}

  /** Trả về thể hiện duy nhất của AuctionManager theo chuẩn Singleton an toàn luồng. */
  public static synchronized AuctionManager getInstance() {
    if (instance == null) {
      instance = new AuctionManager();
    }
    return instance;
  }

  /** Tiêm AuctionDao tùy chỉnh phục vụ kiểm thử hoặc thay đổi tầng lưu trữ. */
  public void setAuctionDao(AuctionDao auctionDao) {
    this.auctionDao = auctionDao;
  }

  /** Đăng ký một Observer nhận thông báo sự kiện đấu giá theo thời gian thực. */
  public void addObserver(AuctionObserver observer) {
    if (observer != null) {
      observers.add(observer);
    }
  }

  /** Lấy danh sách các Observer đang đăng ký theo dõi phiên đấu giá. */
  public List<AuctionObserver> getObservers() {
    return observers;
  }

  /** Mục tiêu: Tạo một phiên cho sản phẩm của người bán đang hoạt động. Lý do: Chặn tài khoản bị khóa và tránh hai phiên active trùng itemId. Triển khai: Khóa theo itemId quanh kiểm tra PENDING/RUNNING và lưu DAO. */
  public Auction createAuction(String itemId, String sellerId, BigDecimal minBidStep,
      LocalDateTime startTime, LocalDateTime endTime) {
    if (itemId == null || itemId.isBlank()) {
      throw new AuctionException("Mã sản phẩm không được để trống");
    }
    if (sellerId == null || sellerId.isBlank()) {
      throw new AuctionException("Mã người bán không được để trống");
    }
    if (minBidStep == null || minBidStep.compareTo(BigDecimal.ZERO) <= 0) {
      throw new AuctionException("Bước giá tối thiểu phải lớn hơn 0");
    }
    if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
      throw new AuctionException("Thời gian kết thúc phải sau thời gian bắt đầu");
    }

    Item item = ItemManager.getInstance().findById(itemId)
        .orElseThrow(() -> new AuctionException("Không tìm thấy sản phẩm: " + itemId));
    if (!sellerId.equals(item.getSellerId())) {
      throw new AuthenticationException("Bạn không phải chủ sở hữu của sản phẩm này");
    }
    User seller = UserManager.getInstance().findById(sellerId)
        .orElseThrow(() -> new AuthenticationException("Không tìm thấy người bán"));
    if (seller.getStatus() == UserStatus.BANNED) {
      throw new AuthenticationException("Tài khoản đã bị khóa");
    }

    Object itemLock = itemAuctionLocks.computeIfAbsent(itemId, ignored -> new Object());
    synchronized (itemLock) {
      boolean alreadyActive = auctionDao.findAll().stream()
          .anyMatch(existing -> itemId.equals(existing.getItemId())
              && (existing.getStatus() == AuctionStatus.PENDING
                  || existing.getStatus() == AuctionStatus.RUNNING));
      if (alreadyActive) {
        throw new AuctionExisted("Sản phẩm đã có phiên đấu giá đang hoạt động: " + itemId);
      }

      Auction auction = new Auction(
          itemId, sellerId, item.getStartingPrice(), minBidStep, startTime, endTime);
      LocalDateTime now = LocalDateTime.now();
      if (!now.isBefore(endTime)) {
        auction.setStatus(AuctionStatus.CANCELED);
      } else if (!now.isBefore(startTime)) {
        auction.setStatus(AuctionStatus.RUNNING);
      }

      auctionDao.save(auction);
      return auction;
    }
  }

  /** Lọc và tìm kiếm danh sách phiên đấu giá theo trạng thái, danh mục và từ khóa. */
  public List<Auction> listAuctions(AuctionStatus statusFilter, ItemCategory categoryFilter,
      String keyword) {
    String normalizedKeyword = (keyword == null || keyword.isBlank())
        ? null
        : keyword.trim().toLowerCase(Locale.ROOT);

    return auctionDao.findAll().stream()
        .filter(auction -> statusFilter == null || auction.getStatus() == statusFilter)
        .filter(auction -> matchesItemFilters(auction, categoryFilter, normalizedKeyword))
        .sorted(Comparator.comparing(Auction::getCreatedAt).reversed())
        .toList();
  }

  /** Lấy toàn bộ các phiên đấu giá thuộc về một người bán cụ thể. */
  public List<Auction> getSellerAuctions(String sellerId) {
    if (sellerId == null || sellerId.isBlank()) {
      return List.of();
    }
    return auctionDao.findBySellerId(sellerId);
  }

  /** Đóng phiên đấu giá thủ công bởi người bán sở hữu phiên hoặc quản trị viên. */
  public void closeAuction(String auctionId, String actorId, boolean isAdmin) {
    Auction auction = auctionDao.findById(auctionId)
        .orElseThrow(() -> new AuctionException("Không tìm thấy phiên đấu giá: " + auctionId));

    if (!isAdmin && (actorId == null || !actorId.equals(auction.getSellerId()))) {
      throw new AuthenticationException("Bạn không có quyền đóng phiên đấu giá này");
    }

    AuctionStatus closedStatus;

    auction.getLock().lock();
    try {
      AuctionStatus current = auction.getStatus();
      if (current == AuctionStatus.FINISHED
          || current == AuctionStatus.PAID
          || current == AuctionStatus.CANCELED) {
        throw new IllegalAuctionStateException("Phiên đấu giá đã kết thúc hoặc bị hủy");
      }

      boolean hasWinner = auction.getTotalBids() > 0 && auction.getCurrentWinnerId() != null;
      closedStatus = hasWinner ? AuctionStatus.FINISHED : AuctionStatus.CANCELED;

      auction.setStatus(closedStatus);
      auctionDao.save(auction);
    } finally {
      auction.getLock().unlock();
    }

    notifyAuctionClosed(auction);
  }

  /**
   * Mục tiêu: Xác nhận thanh toán thắng phiên đấu giá và cộng doanh thu cho người bán.
   * Lý do: Chỉ ghi nhận doanh thu khi người thắng thực sự hoàn tất thanh toán (FINISHED -> PAID).
   * Triển khai: Khóa L1 kiểm tra trạng thái FINISHED và người thắng, chuyển sang PAID, nhả L1 rồi cộng doanh thu người bán.
   */
  public Auction payAuction(String auctionId, String winnerId) {
    if (auctionId == null || auctionId.isBlank()) {
      throw new AuctionException("Mã phiên đấu giá không được để trống");
    }
    if (winnerId == null || winnerId.isBlank()) {
      throw new AuthenticationException("Mã người thanh toán không được để trống");
    }

    Auction auction = DatabaseConnection.runInTransactionIfEnabled(() -> {
      Auction loaded = auctionDao.findById(auctionId)
          .orElseThrow(() -> new AuctionException("Không tìm thấy phiên đấu giá: " + auctionId));

      String sellerId;
      BigDecimal finalPrice;
      loaded.getLock().lock();
      try {
        if (loaded.getStatus() != AuctionStatus.FINISHED) {
          throw new IllegalAuctionStateException(
              "Chỉ có thể thanh toán phiên đấu giá ở trạng thái FINISHED");
        }
        if (!winnerId.equals(loaded.getCurrentWinnerId())) {
          throw new AuthenticationException("Chỉ người thắng phiên mới có thể thanh toán");
        }
        sellerId = loaded.getSellerId();
        finalPrice = loaded.getCurrentPrice();
        loaded.transitionTo(AuctionStatus.PAID);
        auctionDao.save(loaded);
      } finally {
        loaded.getLock().unlock();
      }

      creditSellerRevenue(sellerId, finalPrice);
      return loaded;
    });

    notifyAuctionClosed(auction);
    return auction;
  }

  /**
   * Mục tiêu: Xử lý người thắng bỏ nhận hàng, chuyển phiên sang CANCELED và áp dụng phí phạt 40% giá khởi điểm.
   * Lý do: Bảo vệ người bán bằng khoản bồi thường 40% và hoàn trả phần chênh lệch đã tạm giữ cho người thắng.
   * Triển khai: Khóa L1 xác thực FINISHED/người thắng và đổi sang CANCELED, nhả L1 rồi hoàn tiền thừa (L2 winner) và cộng phạt (L2 seller).
   */
  public BigDecimal forfeitAuction(String auctionId, String winnerId) {
    if (auctionId == null || auctionId.isBlank()) {
      throw new AuctionException("Mã phiên đấu giá không được để trống");
    }
    if (winnerId == null || winnerId.isBlank()) {
      throw new AuthenticationException("Mã người thao tác không được để trống");
    }

    final Auction[] closedAuctionHolder = new Auction[1];
    BigDecimal penalty = DatabaseConnection.runInTransactionIfEnabled(() -> {
      Auction auction = auctionDao.findById(auctionId)
          .orElseThrow(() -> new AuctionException("Không tìm thấy phiên đấu giá: " + auctionId));

      String sellerId;
      BigDecimal finalPrice;
      BigDecimal startingPrice;
      auction.getLock().lock();
      try {
        if (auction.getStatus() != AuctionStatus.FINISHED) {
          throw new IllegalAuctionStateException(
              "Chỉ có thể bỏ nhận hàng cho phiên đấu giá ở trạng thái FINISHED");
        }
        if (!winnerId.equals(auction.getCurrentWinnerId())) {
          throw new AuthenticationException("Chỉ người thắng phiên mới có thể bỏ nhận hàng");
        }
        sellerId = auction.getSellerId();
        finalPrice = auction.getCurrentPrice();
        startingPrice = auction.getStartingPrice();
        auction.setStatus(AuctionStatus.CANCELED);
        auctionDao.save(auction);
      } finally {
        auction.getLock().unlock();
      }

      BigDecimal computedPenalty = calculateForfeitPenalty(startingPrice, finalPrice);
      BigDecimal refund = (finalPrice != null ? finalPrice : BigDecimal.ZERO).subtract(computedPenalty);
      if (refund.compareTo(BigDecimal.ZERO) > 0) {
        UserManager.getInstance().findById(winnerId).ifPresent(winner -> {
          winner.release(refund);
          UserManager.getInstance().save(winner);
        });
      }
      if (computedPenalty.compareTo(BigDecimal.ZERO) > 0) {
        creditSellerRevenue(sellerId, computedPenalty);
      }
      closedAuctionHolder[0] = auction;
      return computedPenalty;
    });

    notifyAuctionClosed(closedAuctionHolder[0]);
    return penalty;
  }

  /** Tính phí phạt 40% giá khởi điểm (làm tròn HALF_UP và không vượt quá số tiền đã tạm giữ). */
  public static BigDecimal calculateForfeitPenalty(BigDecimal startingPrice, BigDecimal finalPrice) {
    if (startingPrice == null || startingPrice.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal rawPenalty = startingPrice.multiply(FORFEIT_PENALTY_RATE)
        .setScale(0, RoundingMode.HALF_UP);
    if (finalPrice != null && finalPrice.compareTo(BigDecimal.ZERO) >= 0) {
      return rawPenalty.min(finalPrice);
    }
    return rawPenalty;
  }

  /** Khởi động bộ lập lịch định kỳ để tự động cập nhật trạng thái các phiên đấu giá. */
  public synchronized void startLifecycleScheduler() {
    if (lifecycleScheduler != null && !lifecycleScheduler.isShutdown()) {
      return;
    }
    lifecycleScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
      Thread thread = new Thread(runnable, "auction-lifecycle-scheduler");
      thread.setDaemon(true); // đánh dấu luồng nền để JVM không bị treo khi tắt
      return thread;
    });
    lifecycleScheduler.scheduleAtFixedRate(
        () -> {
          try {
            tickLifecycle(); // kiểm tra mốc thời gian bắt đầu - kết thúc phiên
          } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Lỗi trong chu kỳ tickLifecycle", e);
          }
        },
        AppConfig.LIFECYCLE_TICK_SECONDS, // thời gian chờ trước khi chạy tickLifecycle() lần đầu tiên sau khi bật scheduler
        AppConfig.LIFECYCLE_TICK_SECONDS, // chu kỳ lặp lại giữa các lần gọi
        TimeUnit.SECONDS); // đơn vị: giây 
  }

  /** Kiểm tra mốc thời gian bắt đầu/kết thúc để chuyển trạng thái phiên và chốt người thắng. */
  public void tickLifecycle() {
    LocalDateTime now = LocalDateTime.now();

    for (Auction auction : auctionDao.findAll()) {
      boolean closed = false;

      auction.getLock().lock();
      try {
        AuctionStatus status = auction.getStatus();
        if (status == AuctionStatus.PENDING
            && auction.getStartTime() != null
            && !now.isBefore(auction.getStartTime())) {
          if (auction.getEndTime() != null && !now.isBefore(auction.getEndTime())) {
            boolean hasWinner = auction.getTotalBids() > 0 && auction.getCurrentWinnerId() != null;
            auction.setStatus(hasWinner ? AuctionStatus.FINISHED : AuctionStatus.CANCELED);
            auctionDao.save(auction);
            closed = true;
          } else {
            auction.setStatus(AuctionStatus.RUNNING);
            auctionDao.save(auction);
          }
        } else if (status == AuctionStatus.RUNNING
            && auction.getEndTime() != null
            && !now.isBefore(auction.getEndTime())) {
          boolean hasWinner = auction.getTotalBids() > 0 && auction.getCurrentWinnerId() != null;
          auction.setStatus(hasWinner ? AuctionStatus.FINISHED : AuctionStatus.CANCELED);
          auctionDao.save(auction);
          closed = true;
        }
      } finally {
        auction.getLock().unlock();
      }

      if (closed) {
        notifyAuctionClosed(auction);
      }
    }
  }

  /** Tìm kiếm thông tin chi tiết một phiên đấu giá theo mã định danh. */
  public Optional<Auction> findById(String auctionId) {
    return auctionDao.findById(auctionId);
  }

  /** Lưu đồng bộ trạng thái phiên đấu giá xuống tầng DAO. */
  public void save(Auction auction) {
    if (auction != null) {
      auctionDao.save(auction);
    }
  }

  /** Đếm tổng số phiên đấu giá hiện có trong hệ thống. */
  public int count() {
    return auctionDao.count();
  }

  /** Đặt lại DAO về trạng thái rỗng, dừng scheduler và xóa toàn bộ Observer phục vụ kiểm thử. */
  public synchronized void reset() {
    if (lifecycleScheduler != null) {
      lifecycleScheduler.shutdownNow();
      lifecycleScheduler = null;
    }
    this.auctionDao = new InMemoryAuctionDao();
    this.observers.clear();
  }

  /** Kiểm tra phiên đấu giá có khớp bộ lọc danh mục sản phẩm và từ khóa hay không. */
  private boolean matchesItemFilters(Auction auction, ItemCategory categoryFilter,
      String normalizedKeyword) {
    if (categoryFilter == null && normalizedKeyword == null) {
      return true;
    }
    Optional<Item> itemOpt = ItemManager.getInstance().findById(auction.getItemId());
    if (categoryFilter != null
        && (itemOpt.isEmpty() || itemOpt.get().getCategory() != categoryFilter)) {
      return false;
    }
    if (normalizedKeyword == null) {
      return true;
    }
    if (auction.getId() != null
        && auction.getId().toLowerCase(Locale.ROOT).contains(normalizedKeyword)) {
      return true;
    }
    if (itemOpt.isEmpty()) {
      return false;
    }
    Item item = itemOpt.get();
    boolean nameMatch = item.getName() != null
        && item.getName().toLowerCase(Locale.ROOT).contains(normalizedKeyword);
    boolean descMatch = item.getDescription() != null
        && item.getDescription().toLowerCase(Locale.ROOT).contains(normalizedKeyword);
    return nameMatch || descMatch;
  }

  /** Cộng doanh thu bán hàng cho người bán và đồng bộ xuống DAO sau khi đã nhả khóa phiên. */
  private void creditSellerRevenue(String sellerId, BigDecimal amount) {
    if (sellerId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    UserManager.getInstance().findById(sellerId).ifPresent(seller -> {
      seller.addRevenue(amount);
      UserManager.getInstance().save(seller);
    });
  }

  /** Thông báo sự kiện đóng phiên đến toàn bộ Observer sau khi đã nhả khóa L1. */
  private void notifyAuctionClosed(Auction auction) {
    for (AuctionObserver observer : observers) {
      try {
        observer.onAuctionClosed(auction);
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Lỗi khi gửi thông báo onAuctionClosed tới Observer", e);
      }
    }
  }
}
