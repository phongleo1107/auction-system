package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi giá đặt không hợp lệ (thấp hơn bước giá tối thiểu hoặc tự đặt phiên của mình).
 * Lý do: Giữ tính hợp lệ cho từng giao dịch đặt giá.
 * Triển khai: Kế thừa AuctionException.
 */
public class InvalidBidException extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ giá đặt không hợp lệ với thông điệp lỗi. */
  public InvalidBidException(String message) {
    super(message);
  }
}
