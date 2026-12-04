package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi chuyển trạng thái phiên đấu giá không hợp lệ.
 * Lý do: Bảo vệ quy tắc State Machine của vòng đời phiên đấu giá.
 * Triển khai: Kế thừa AuctionException.
 */
public class IllegalAuctionStateException extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ sai trạng thái phiên đấu giá với thông điệp lỗi. */
  public IllegalAuctionStateException(String message) {
    super(message);
  }
}
