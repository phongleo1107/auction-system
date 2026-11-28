package com.team.auction.model.enums;

/**
 * Mục tiêu: Định nghĩa trạng thái của một lượt đặt giá.
 * Lý do: Theo dõi lượt đặt giá hợp lệ, đã bị vượt qua hay không hợp lệ.
 * Triển khai: Liệt kê VALID, OUTBID và REJECTED.
 */
public enum BidStatus {
  VALID,
  OUTBID,
  REJECTED
}
