package com.team.auction.model.entity;

import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.exception.AuctionClosedException;
import com.team.auction.model.exception.IllegalAuctionStateException;
import com.team.auction.model.exception.InvalidBidException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Mục tiêu: Đại diện cho một phiên đấu giá với đầy đủ trạng thái, giá hiện tại và khóa đồng thời.
 * Lý do: Đảm bảo đặt giá, gia hạn thời gian và chuyển trạng thái nhất quán dưới nhiều luồng.
 * Triển khai: Dùng ReentrantLock transient cho Gson JSON và volatile cho các trường trạng thái đọc nhanh.
 */
public class Auction extends Entity {

  private transient volatile ReentrantLock lock = new ReentrantLock();
  private final String itemId;
  private final String sellerId;
  private BigDecimal startingPrice;
  private volatile BigDecimal currentPrice;
  private BigDecimal minBidStep;
  private volatile String currentWinnerId;
  private volatile int totalBids;
  private LocalDateTime startTime;
  private volatile LocalDateTime endTime;
  private volatile AuctionStatus status;

  /** Khởi tạo phiên đấu giá mới với giá khởi điểm, bước giá, khung thời gian và trạng thái PENDING. */
  public Auction(String itemId, String sellerId, BigDecimal startingPrice,
      BigDecimal minBidStep, LocalDateTime startTime, LocalDateTime endTime) {
    super();
    this.itemId = itemId != null ? itemId.trim() : null;
    this.sellerId = sellerId != null ? sellerId.trim() : null;
    this.startingPrice = startingPrice;
    this.currentPrice = startingPrice;
    this.minBidStep = minBidStep;
    this.startTime = startTime;
    this.endTime = endTime;
    this.status = AuctionStatus.PENDING;
  }

  /** Khôi phục phiên đấu giá đầy đủ trạng thái từ bản ghi cơ sở dữ liệu (JDBC). */
  public static Auction rehydrate(String id, String itemId, String sellerId,
      BigDecimal startingPrice, BigDecimal currentPrice, BigDecimal minBidStep,
      String currentWinnerId, int totalBids, LocalDateTime startTime, LocalDateTime endTime,
      AuctionStatus status, LocalDateTime createdAt) {
    Auction auction = new Auction(itemId, sellerId, startingPrice, minBidStep, startTime, endTime);
    auction.setId(id);
    auction.setCreatedAt(createdAt);
    auction.currentPrice = currentPrice != null ? currentPrice : startingPrice;
    auction.currentWinnerId = currentWinnerId;
    auction.totalBids = Math.max(0, totalBids);
    auction.status = status != null ? status : AuctionStatus.PENDING;
    return auction;
  }

  /** Thực hiện đặt giá an toàn luồng trên phiên đấu giá và trả về giao dịch đặt giá. */
  public BidTransaction placeBid(String bidderId, BigDecimal amount) {
    ReentrantLock auctionLock = getLock();
    auctionLock.lock();
    try {
      if (status != AuctionStatus.RUNNING) {
        throw new AuctionClosedException("Phiên đấu giá không ở trạng thái RUNNING");
      }
      if (endTime != null && !LocalDateTime.now().isBefore(endTime)) {
        status = (totalBids > 0 && currentWinnerId != null)
            ? AuctionStatus.FINISHED
            : AuctionStatus.CANCELED;
        throw new AuctionClosedException("Phiên đấu giá đã hết thời gian");
      }
      if (bidderId == null || bidderId.isBlank()) {
        throw new InvalidBidException("Mã người đặt giá không được để trống");
      }
      String cleanBidderId = bidderId.trim();
      if (sellerId != null && sellerId.trim().equals(cleanBidderId)) {
        throw new InvalidBidException("Người bán không thể tự đặt giá cho phiên của mình");
      }
      if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
        throw new InvalidBidException("Giá đặt phải lớn hơn 0");
      }

      BigDecimal minAllowed = computeMinNextBid();
      if (amount.compareTo(minAllowed) < 0) {
        throw new InvalidBidException(
            "Giá đặt (" + amount + ") phải đạt tối thiểu " + minAllowed);
      }

      BidTransaction transaction = new BidTransaction(id, cleanBidderId, amount);
      currentPrice = amount;
      currentWinnerId = cleanBidderId;
      totalBids++;
      return transaction;
    } finally {
      auctionLock.unlock();
    }
  }

  /** Gia hạn thời gian kết thúc phiên thêm số giây chỉ định để chống đặt giá phút chót. */
  public void extend(int extensionSeconds) {
    if (extensionSeconds <= 0) {
      throw new IllegalArgumentException("Thời gian gia hạn phải lớn hơn 0 giây");
    }
    ReentrantLock auctionLock = getLock();
    auctionLock.lock();
    try {
      if (status != AuctionStatus.RUNNING) {
        throw new IllegalAuctionStateException(
            "Chỉ có thể gia hạn phiên đấu giá đang ở trạng thái RUNNING (hiện tại: " + status + ")");
      }
      if (endTime == null) {
        throw new IllegalAuctionStateException("Phiên đấu giá chưa có thời điểm kết thúc");
      }
      endTime = endTime.plusSeconds(extensionSeconds);
    } finally {
      auctionLock.unlock();
    }
  }

  /** Kiểm tra phiên đấu giá đang mở và vẫn nằm trong khung thời gian hợp lệ hay không. */
  public boolean isActive() {
    LocalDateTime now = LocalDateTime.now();
    return status == AuctionStatus.RUNNING
        && (startTime == null || !now.isBefore(startTime))
        && (endTime == null || now.isBefore(endTime));
  }

  /** Tính số giây còn lại cho đến khi phiên đấu giá kết thúc (trả về 0 nếu không hoạt động). */
  public long getRemainingSeconds() {
    if (!isActive() || endTime == null) {
      return 0;
    }
    long seconds = Duration.between(LocalDateTime.now(), endTime).getSeconds();
    return Math.max(0, seconds);
  }

  /** Tính mức giá tối thiểu hợp lệ cho lượt đặt giá kế tiếp một cách an toàn luồng. */
  public BigDecimal minNextBid() {
    ReentrantLock auctionLock = getLock();
    auctionLock.lock();
    try {
      return computeMinNextBid();
    } finally {
      auctionLock.unlock();
    }
  }

  /** Lấy ảnh chụp nhất quán các trường biến động của phiên đấu giá bên trong khóa Auction.lock. */
  public Snapshot getSnapshot() {
    ReentrantLock auctionLock = getLock();
    auctionLock.lock();
    try {
      return new Snapshot(
          currentPrice,
          currentWinnerId,
          totalBids,
          endTime,
          computeMinNextBid());
    } finally {
      auctionLock.unlock();
    }
  }

  /** Tính mức giá tối thiểu hợp lệ cho lượt đặt giá kế tiếp khi đã giữ khóa phiên. */
  private BigDecimal computeMinNextBid() {
    BigDecimal step = (minBidStep != null && minBidStep.compareTo(BigDecimal.ZERO) > 0)
        ? minBidStep
        : BigDecimal.ONE;
    return (totalBids == 0) ? startingPrice : currentPrice.add(step);
  }

  /** Kiểm tra phiên đấu giá có đang nằm trong cửa sổ Anti-Sniping (những giây cuối) hay không. */
  public boolean isInSnipingWindow(int thresholdSeconds) {
    if (thresholdSeconds <= 0 || !isActive() || endTime == null) {
      return false;
    }
    return getRemainingSeconds() <= thresholdSeconds;
  }

  /** Chuyển trạng thái phiên đấu giá sang trạng thái kế tiếp theo quy tắc hợp lệ. */
  public void transitionTo(AuctionStatus nextStatus) {
    if (nextStatus == null) {
      throw new IllegalAuctionStateException("Trạng thái phiên đấu giá không được để trống");
    }
    ReentrantLock auctionLock = getLock();
    auctionLock.lock();
    try {
      if (status == null) {
        throw new IllegalAuctionStateException("Phiên đấu giá chưa có trạng thái hợp lệ");
      }
      if (nextStatus == status) {
        return;
      }
      if (nextStatus == AuctionStatus.RUNNING
          && endTime != null
          && !LocalDateTime.now().isBefore(endTime)) {
        throw new IllegalAuctionStateException("Không thể bắt đầu phiên đấu giá đã hết thời gian");
      }

      boolean validTransition = switch (status) {
        case PENDING -> nextStatus == AuctionStatus.RUNNING || nextStatus == AuctionStatus.CANCELED;
        case RUNNING -> nextStatus == AuctionStatus.FINISHED || nextStatus == AuctionStatus.CANCELED;
        case FINISHED -> nextStatus == AuctionStatus.PAID;
        case PAID, CANCELED -> false;
      };
      if (!validTransition) {
        throw new IllegalAuctionStateException(
            "Không thể chuyển trạng thái từ " + status + " sang " + nextStatus);
      }
      if (nextStatus == AuctionStatus.PAID && currentWinnerId == null) {
        throw new IllegalAuctionStateException("Không thể thanh toán phiên đấu giá chưa có người thắng");
      }
      status = nextStatus;
    } finally {
      auctionLock.unlock();
    }
  }

  /** Lấy khóa ReentrantLock đồng bộ phiên (tự khởi tạo lại nếu đối tượng được giải tuần tự từ JSON). */
  public ReentrantLock getLock() {
    ReentrantLock local = lock;
    if (local == null) {
      synchronized (this) {
        local = lock;
        if (local == null) {
          local = new ReentrantLock();
          lock = local;
        }
      }
    }
    return local;
  }

  /** Lấy mã sản phẩm đang được đem ra đấu giá. */
  public String getItemId() {
    return itemId;
  }

  /** Lấy mã người bán tạo phiên đấu giá. */
  public String getSellerId() {
    return sellerId;
  }

  /** Lấy giá khởi điểm ban đầu của phiên đấu giá. */
  public BigDecimal getStartingPrice() {
    return startingPrice;
  }

  /** Lấy mức giá cao nhất hiện tại của phiên đấu giá. */
  public BigDecimal getCurrentPrice() {
    return currentPrice;
  }

  /** Lấy bước giá tối thiểu cho mỗi lượt đặt giá tiếp theo. */
  public BigDecimal getMinBidStep() {
    return minBidStep;
  }

  /** Lấy mã người dùng đang dẫn đầu phiên đấu giá. */
  public String getCurrentWinnerId() {
    return currentWinnerId;
  }

  /** Lấy tổng số lượt đặt giá hợp lệ đã ghi nhận trong phiên. */
  public int getTotalBids() {
    return totalBids;
  }

  /** Lấy thời điểm bắt đầu phiên đấu giá. */
  public LocalDateTime getStartTime() {
    return startTime;
  }

  /** Lấy thời điểm kết thúc phiên đấu giá. */
  public LocalDateTime getEndTime() {
    return endTime;
  }

  /** Lấy trạng thái hiện tại của phiên đấu giá. */
  public AuctionStatus getStatus() {
    return status;
  }

  /** Cập nhật trạng thái hiện tại của phiên đấu giá một cách an toàn luồng (không cho phép null). */
  public void setStatus(AuctionStatus status) {
    if (status == null) {
      throw new IllegalAuctionStateException("Trạng thái phiên đấu giá không được để trống");
    }
    ReentrantLock auctionLock = getLock();
    auctionLock.lock();
    try {
      this.status = status;
    } finally {
      auctionLock.unlock();
    }
  }

  /**
   * Mục tiêu: Đại diện cho ảnh chụp trạng thái nhất quán tại một thời điểm của phiên đấu giá.
   * Lý do: Tránh đọc lệch giữa giá hiện tại, người dẫn đầu, số lượt đặt, thời điểm kết thúc và giá tối thiểu kế tiếp.
   * Triển khai: Bản ghi bất biến được khởi tạo trọn vẹn bên trong khóa Auction.lock.
   */
  public record Snapshot(
      BigDecimal currentPrice,
      String currentWinnerId,
      int totalBids,
      LocalDateTime endTime,
      BigDecimal minNextBid) {}
}
