package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi xác thực đăng nhập hoặc thiếu quyền truy cập.
 * Lý do: Bảo vệ các thao tác yêu cầu đăng nhập hoặc quyền ADMIN.
 * Triển khai: Kế thừa AuctionException.
 */
public class AuthenticationException extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ xác thực hoặc phân quyền với thông điệp lỗi. */
  public AuthenticationException(String message) {
    super(message);
  }
}
