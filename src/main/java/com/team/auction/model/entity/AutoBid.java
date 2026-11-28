package com.team.auction.model.entity;

import java.math.BigDecimal;

/**
 * Mục tiêu: Lưu cấu hình đặt giá tự động của một người mua cho một phiên đấu giá.
 * Lý do: Hỗ trợ hệ thống tự động nâng giá thay người dùng đến mức tối đa đã đặt.
 * Triển khai: Kế thừa Entity với auctionId, bidderId, maxAmount và trạng thái active.
 */
public class AutoBid extends Entity {

  private final String auctionId;
  private final String bidderId;
  private BigDecimal maxAmount;
  private boolean active;

  public AutoBid(String auctionId, String bidderId, BigDecimal maxAmount) {
    super();
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.maxAmount = maxAmount;
    this.active = true;
  }

  public String getAuctionId() {
    return auctionId;
  }

  public String getBidderId() {
    return bidderId;
  }

  public BigDecimal getMaxAmount() {
    return maxAmount;
  }

  public void setMaxAmount(BigDecimal maxAmount) {
    this.maxAmount = maxAmount;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }
}
