package com.team.auction.model.enums;

/**
 * Mục tiêu: Định nghĩa các trạng thái vòng đời của một phiên đấu giá.
 * Lý do: Kiểm soát luồng chuyển trạng thái hợp lệ từ lúc tạo đến khi kết thúc.
 * Triển khai: Liệt kê các trạng thái PENDING, RUNNING, FINISHED, PAID và CANCELED.
 */
public enum AuctionStatus {
  PENDING,
  RUNNING,
  FINISHED,
  PAID,
  CANCELED
}
