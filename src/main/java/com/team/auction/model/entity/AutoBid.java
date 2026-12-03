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
  private volatile BigDecimal maxAmount;
  private volatile boolean active;

  /** Khởi tạo cấu hình đặt giá tự động cho người mua tại một phiên đấu giá. */
  public AutoBid(String auctionId, String bidderId, BigDecimal maxAmount) {
    super();
    if (auctionId == null || auctionId.isBlank()) {
      throw new IllegalArgumentException("Mã phiên đấu giá không được để trống");
    }
    if (bidderId == null || bidderId.isBlank()) {
      throw new IllegalArgumentException("Mã người đặt giá không được để trống");
    }
    if (maxAmount == null || maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Mức giá tối đa phải lớn hơn 0");
    }
    this.auctionId = auctionId.trim();
    this.bidderId = bidderId.trim();
    this.maxAmount = maxAmount;
    this.active = true;
  }

  /** Lấy mã phiên đấu giá gắn với cấu hình đặt giá tự động. */
  public String getAuctionId() {
    return auctionId;
  }

  /** Lấy mã người đặt giá của cấu hình tự động. */
  public String getBidderId() {
    return bidderId;
  }

  /** Lấy mức giá tối đa được phép đặt tự động. */
  public BigDecimal getMaxAmount() {
    return maxAmount;
  }

  /** Cập nhật mức giá tối đa cho cấu hình đặt giá tự động (phải lớn hơn 0). */
  public void setMaxAmount(BigDecimal maxAmount) {
    if (maxAmount == null || maxAmount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Mức giá tối đa phải lớn hơn 0");
    }
    this.maxAmount = maxAmount;
  }

  /** Kiểm tra cấu hình đặt giá tự động có đang kích hoạt hay không. */
  public boolean isActive() {
    return active;
  }

  /** Bật hoặc tắt trạng thái kích hoạt của cấu hình đặt giá tự động. */
  public void setActive(boolean active) {
    this.active = active;
  }
}
