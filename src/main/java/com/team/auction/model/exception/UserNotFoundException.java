package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi không tìm thấy người dùng theo ID hoặc username.
 * Lý do: Phân biệt lỗi thiếu dữ liệu người dùng với các lỗi nghiệp vụ khác.
 * Triển khai: Kế thừa AuctionException.
 */
public class UserNotFoundException extends AuctionException {

  public UserNotFoundException(String message) {
    super(message);
  }
}
