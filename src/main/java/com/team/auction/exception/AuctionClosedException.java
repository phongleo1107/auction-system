package com.team.auction.exception;

/**
 * Mục đích: Ngoại lệ ném ra khi cố gắng đặt giá vào phiên đã kết thúc hoặc không mở.
 * Lý do: Ngăn chặn thao tác đặt giá sai trạng thái vòng đời của phiên đấu giá.
 * Triển khai: Kế thừa Exception, nhận thông báo lỗi và gọi super(message).
 */
public class AuctionClosedException extends Exception {
  private static final long serialVersionUID = 1L;

  /**
   * Mục đích: Khởi tạo ngoại lệ AuctionClosedException kèm thông báo lỗi.
   * Lý do: Cho người dùng biết phiên đấu giá đã ở trạng thái FINISHED, CANCELED hoặc chưa RUNNING.
   * Triển khai: Gọi super(message) của lớp Exception.
   */
  public AuctionClosedException(String message) {
    super(message);
  }
}
