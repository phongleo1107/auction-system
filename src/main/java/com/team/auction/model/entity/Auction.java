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

  /**
   * Mục tiêu: Thực hiện đặt giá an toàn luồng trên phiên đấu giá.
   * Lý do: Kiểm tra trạng thái, thời gian, người bán, bước giá tối thiểu và cập nhật người dẫn đầu.
   * Triển khai: TODO dùng lock.lock()/unlock() kiểm tra điều kiện hợp lệ và cập nhật currentPrice, currentWinnerId, totalBids.
   */
  public BidTransaction placeBid(String bidderId, BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Triển khai Auction.placeBid với ReentrantLock");
  }

  /**
   * Mục tiêu: Gia hạn thời gian kết thúc phiên khi có bid hợp lệ ở những giây cuối.
   * Lý do: Hỗ trợ cơ chế Anti-Sniping chống đặt giá phút chót.
   * Triển khai: TODO cộng thêm extensionSeconds vào endTime trong vùng khóa lock.
   */
  public void extend(int extensionSeconds) {
    throw new UnsupportedOperationException("TODO: Gia hạn endTime trong Auction.extend");
  }

  /**
   * Mục tiêu: Chuyển trạng thái phiên đấu giá theo State Machine hợp lệ.
   * Lý do: Đảm bảo phiên chỉ chuyển đúng luồng PENDING -> RUNNING -> FINISHED/CANCELED.
   * Triển khai: TODO kiểm tra chuyển trạng thái hợp lệ và cập nhật status dưới lock.
   */
  public void transitionTo(AuctionStatus nextStatus) {
    throw new UnsupportedOperationException("TODO: Chuyển trạng thái Auction.transitionTo");
  }

  public ReentrantLock getLock() {
    return lock;
  }

  public String getItemId() {
    return itemId;
  }

  public String getSellerId() {
    return sellerId;
  }

  public BigDecimal getStartingPrice() {
    return startingPrice;
  }

  public BigDecimal getCurrentPrice() {
    return currentPrice;
  }

  public BigDecimal getMinBidStep() {
    return minBidStep;
  }

  public String getCurrentWinnerId() {
    return currentWinnerId;
  }

  public int getTotalBids() {
    return totalBids;
  }

  public LocalDateTime getStartTime() {
    return startTime;
  }

  public LocalDateTime getEndTime() {
    return endTime;
  }

  public AuctionStatus getStatus() {
    return status;
  }

  public void setStatus(AuctionStatus status) {
    this.status = status;
  }
}
