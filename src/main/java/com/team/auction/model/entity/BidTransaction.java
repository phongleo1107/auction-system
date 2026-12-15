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
  private volatile BidStatus status;

  /** Khởi tạo giao dịch đặt giá mới với thời điểm hiện tại và trạng thái hợp lệ. */
  public BidTransaction(String auctionId, String bidderId, BigDecimal amount) {
    super();
    if (auctionId == null || auctionId.isBlank()) {
      throw new IllegalArgumentException("Mã phiên đấu giá không được để trống");
    }
    if (bidderId == null || bidderId.isBlank()) {
      throw new IllegalArgumentException("Mã người đặt giá không được để trống");
    }
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Số tiền đặt giá phải lớn hơn 0");
    }
    this.auctionId = auctionId.trim();
    this.bidderId = bidderId.trim();
    this.amount = amount;
    this.bidTime = LocalDateTime.now();
    this.status = BidStatus.VALID;
  }

  /** Khởi tạo riêng tư phục vụ khôi phục giao dịch đặt giá từ cơ sở dữ liệu. */
  private BidTransaction(String id, String auctionId, String bidderId, BigDecimal amount,
      LocalDateTime bidTime, BidStatus status, LocalDateTime createdAt) {
    super(id);
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.amount = amount;
    this.bidTime = bidTime != null ? bidTime : LocalDateTime.now();
    this.status = status != null ? status : BidStatus.VALID;
    setCreatedAt(createdAt);
  }

  /** Khôi phục giao dịch đặt giá đầy đủ thông tin từ bản ghi cơ sở dữ liệu (JDBC). */
  public static BidTransaction rehydrate(String id, String auctionId, String bidderId,
      BigDecimal amount, LocalDateTime bidTime, BidStatus status, LocalDateTime createdAt) {
    return new BidTransaction(id, auctionId, bidderId, amount, bidTime, status, createdAt);
  }

  /** Lấy mã phiên đấu giá của giao dịch đặt giá. */
  public String getAuctionId() {
    return auctionId;
  }

  /** Lấy mã người thực hiện đặt giá. */
  public String getBidderId() {
    return bidderId;
  }

  /** Lấy số tiền đã đặt trong giao dịch. */
  public BigDecimal getAmount() {
    return amount;
  }

  /** Lấy thời điểm thực hiện đặt giá. */
  public LocalDateTime getBidTime() {
    return bidTime;
  }

  /** Lấy trạng thái hiện tại của lượt đặt giá. */
  public BidStatus getStatus() {
    return status;
  }

  /** Cập nhật trạng thái cho lượt đặt giá (không cho phép null). */
  public void setStatus(BidStatus status) {
    if (status == null) {
      throw new IllegalArgumentException("Trạng thái lượt đặt giá không được để trống");
    }
    this.status = status;
  }
}
