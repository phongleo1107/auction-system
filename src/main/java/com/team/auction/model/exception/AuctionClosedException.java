package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi thao tác trên phiên đấu giá đã đóng hoặc kết thúc.
 * Lý do: Ngăn đặt giá vào phiên không còn ở trạng thái RUNNING.
 * Triển khai: Kế thừa AuctionException.
 */
public class AuctionClosedException extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ phiên đấu giá đã đóng với thông điệp lỗi. */
  public AuctionClosedException(String message) {
    super(message);
  }
}
