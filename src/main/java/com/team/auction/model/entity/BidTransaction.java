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

  /** Khởi tạo giao dịch đặt giá mới với thời điểm hiện tại và trạng thái hợp lệ. */
  public BidTransaction(String auctionId, String bidderId, BigDecimal amount) {
    super();
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.amount = amount;
    this.bidTime = LocalDateTime.now();
    this.status = BidStatus.VALID;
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

  /** Cập nhật trạng thái cho lượt đặt giá. */
  public void setStatus(BidStatus status) {
    this.status = status;
  }
}
