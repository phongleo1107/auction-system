package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi đăng ký tài khoản hoặc tạo phiên bị trùng định danh.
 * Lý do: Đảm bảo tính duy nhất của username/email và ID.
 * Triển khai: Kế thừa AuctionException.
 */
public class UserExisted extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ trùng người dùng với thông điệp lỗi. */
  public UserExisted(String message) {
    super(message);
  }
}
