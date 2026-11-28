package com.team.auction.model.entity;

import com.team.auction.model.enums.BidStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mục tiêu: Lưu trữ thông tin một lượt đặt giá trong phiên đấu giá.
 * Lý do: Cung cấp lịch sử biến động giá để hiển thị bảng và biểu đồ realtime.
 * Triển khai: Kế thừa Entity và lưu auctionId, bidderId, amount, bidTime, status.
 */
public class BidTransaction extends Entity {

  private final String auctionId;
  private final String bidderId;
  private final BigDecimal amount;
  private final LocalDateTime bidTime;
  private BidStatus status;

  public BidTransaction(String auctionId, String bidderId, BigDecimal amount) {
    super();
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.amount = amount;
    this.bidTime = LocalDateTime.now();
    this.status = BidStatus.VALID;
  }

  public String getAuctionId() {
    return auctionId;
  }

  public String getBidderId() {
    return bidderId;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public LocalDateTime getBidTime() {
    return bidTime;
  }

  public BidStatus getStatus() {
    return status;
  }

  public void setStatus(BidStatus status) {
    this.status = status;
  }
}
