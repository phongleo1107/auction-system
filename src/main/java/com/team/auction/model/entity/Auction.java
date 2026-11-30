package com.team.auction.model.entity;

import com.team.auction.model.enums.AuctionStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Mục tiêu: Đại diện cho một phiên đấu giá với đầy đủ trạng thái, giá hiện tại và khóa đồng thời.
 * Lý do: Đảm bảo đặt giá, gia hạn thời gian và chuyển trạng thái nhất quán dưới nhiều luồng.
 * Triển khai: Sử dụng ReentrantLock riêng cho từng phiên và cập nhật bất biến ngoài lock khi notify.
 */
public class Auction extends Entity {

  private final ReentrantLock lock = new ReentrantLock();
  private final String itemId;
  private final String sellerId;
  private BigDecimal startingPrice;
  private BigDecimal currentPrice;
  private BigDecimal minBidStep;
  private String currentWinnerId;
  private int totalBids;
  private LocalDateTime startTime;
  private LocalDateTime endTime;
  private AuctionStatus status;

  /** Khởi tạo phiên đấu giá mới với giá khởi điểm, bước giá, khung thời gian và trạng thái PENDING. */
  public Auction(String itemId, String sellerId, BigDecimal startingPrice,
      BigDecimal minBidStep, LocalDateTime startTime, LocalDateTime endTime) {
    super();
    this.itemId = itemId;
    this.sellerId = sellerId;
    this.startingPrice = startingPrice;
    this.currentPrice = startingPrice;
    this.minBidStep = minBidStep;
    this.startTime = startTime;
    this.endTime = endTime;
    this.status = AuctionStatus.PENDING;
  }

  /** Thực hiện đặt giá an toàn luồng trên phiên đấu giá và trả về giao dịch đặt giá. */
  public BidTransaction placeBid(String bidderId, BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Triển khai Auction.placeBid với ReentrantLock");
  }

  /** Gia hạn thời gian kết thúc phiên thêm số giây chỉ định để chống đặt giá phút chót. */
  public void extend(int extensionSeconds) {
    throw new UnsupportedOperationException("TODO: Gia hạn endTime trong Auction.extend");
  }

  /** Chuyển trạng thái phiên đấu giá sang trạng thái kế tiếp theo quy tắc hợp lệ. */
  public void transitionTo(AuctionStatus nextStatus) {
    throw new UnsupportedOperationException("TODO: Chuyển trạng thái Auction.transitionTo");
  }

  /** Lấy đối tượng khóa ReentrantLock dùng để đồng bộ thao tác trên phiên đấu giá. */
  public ReentrantLock getLock() {
    return lock;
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

  /** Cập nhật trạng thái hiện tại của phiên đấu giá. */
  public void setStatus(AuctionStatus status) {
    this.status = status;
  }
}
