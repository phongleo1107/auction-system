package com.team.auction.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mục tiêu: Lưu cấu hình đặt giá tự động của một người mua cho một phiên đấu giá.
 * Lý do: Hỗ trợ hệ thống tự động nâng giá thay người dùng đến mức tối đa với bước nhảy tùy chỉnh.
 * Triển khai: Kế thừa Entity với auctionId, bidderId, maxAmount, step tùy chọn và trạng thái active.
 */
public class AutoBid extends Entity {

  private final String auctionId;
  private final String bidderId;
  private volatile BigDecimal maxAmount;
  private volatile BigDecimal step;
  private volatile boolean active;

  /** Khởi tạo cấu hình đặt giá tự động sử dụng bước giá mặc định của phiên đấu giá. */
  public AutoBid(String auctionId, String bidderId, BigDecimal maxAmount) {
    this(auctionId, bidderId, maxAmount, null);
  }

  /** Khởi tạo cấu hình đặt giá tự động với mức giá tối đa và bước nhảy tùy chọn (null nếu dùng mặc định). */
  public AutoBid(String auctionId, String bidderId, BigDecimal maxAmount, BigDecimal step) {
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
    validateStep(step);
    this.auctionId = auctionId.trim();
    this.bidderId = bidderId.trim();
    this.maxAmount = maxAmount;
    this.step = step;
    this.active = true;
  }

  /** Khôi phục đối tượng AutoBid đầy đủ từ cơ sở dữ liệu MySQL (bao gồm id, step, active và createdAt). */
  public static AutoBid rehydrate(String id, String auctionId, String bidderId,
      BigDecimal maxAmount, BigDecimal step, boolean active, LocalDateTime createdAt) {
    AutoBid autoBid = new AutoBid(auctionId, bidderId, maxAmount, step);
    if (id != null && !id.isBlank()) {
      autoBid.setId(id.trim());
    }
    autoBid.setActive(active);
    if (createdAt != null) {
      autoBid.setCreatedAt(createdAt);
    }
    return autoBid;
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

  /** Lấy bước nhảy tùy chỉnh của cấu hình đặt giá tự động (null nghĩa là theo bước giá tối thiểu của phiên). */
  public BigDecimal getStep() {
    return step;
  }

  /** Cập nhật bước nhảy tùy chỉnh cho đặt giá tự động (cho phép null hoặc số dương lớn hơn 0). */
  public void setStep(BigDecimal step) {
    validateStep(step);
    this.step = step;
  }

  /** Kiểm tra cấu hình đặt giá tự động có đang kích hoạt hay không. */
  public boolean isActive() {
    return active;
  }

  /** Bật hoặc tắt trạng thái kích hoạt của cấu hình đặt giá tự động. */
  public void setActive(boolean active) {
    this.active = active;
  }

  /** Kiểm tra bước nhảy tùy chỉnh phải là null hoặc số lớn hơn 0. */
  private static void validateStep(BigDecimal step) {
    if (step != null && step.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Bước nhảy đặt giá tự động phải lớn hơn 0");
    }
  }
}
