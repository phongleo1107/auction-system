package com.team.auction.model;

/**
 * Mục đích: Enum định nghĩa các trạng thái vòng đời của một phiên đấu giá.
 * Lý do: Đảm bảo tính nhất quán của trạng thái phiên (OPEN, RUNNING, FINISHED, PAID, CANCELED).
 * Triển khai: Khai báo tập hằng số enum trạng thái.
 */
public enum AuctionStatus {
  /**
   * Phiên vừa tạo, chờ bắt đầu.
   */
  OPEN,

  /**
   * Phiên đang diễn ra, cho phép người dùng đặt giá.
   */
  RUNNING,

  /**
   * Phiên đã kết thúc thời gian đấu giá.
   */
  FINISHED,

  /**
   * Người thắng đã thanh toán thành công cho phiên.
   */
  PAID,

  /**
   * Phiên bị người bán hoặc admin hủy bỏ.
   */
  CANCELED
}
