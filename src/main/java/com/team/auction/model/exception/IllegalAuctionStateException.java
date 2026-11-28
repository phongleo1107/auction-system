package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi chuyển trạng thái phiên đấu giá không hợp lệ.
 * Lý do: Bảo vệ quy tắc State Machine của vòng đời phiên đấu giá.
 * Triển khai: Kế thừa AuctionException.
 */
public class IllegalAuctionStateException extends AuctionException {

  public IllegalAuctionStateException(String message) {
    super(message);
  }
}
