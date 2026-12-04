package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi số dư tài khoản không đủ để đặt giá hoặc tạm giữ.
 * Lý do: Đảm bảo người dùng có đủ tiền trước khi ghi nhận lượt đặt giá.
 * Triển khai: Kế thừa AuctionException.
 */
public class InsufficientBalanceException extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ thiếu số dư tài khoản với thông điệp lỗi. */
  public InsufficientBalanceException(String message) {
    super(message);
  }
}
