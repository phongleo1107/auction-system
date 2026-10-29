package com.team.auction.exception;

/**
 * Mục đích: Ngoại lệ ném ra khi giá đặt không hợp lệ (nhỏ hơn hoặc bằng giá hiện tại).
 * Lý do: Ràng buộc quy tắc nghiệp vụ đấu giá, đảm bảo lượt bid mới phải cao hơn lượt bid trước.
 * Triển khai: Kế thừa Exception, nhận thông báo lỗi và gọi super(message).
 */
public class InvalidBidException extends Exception {
  private static final long serialVersionUID = 1L;

  /**
   * Mục đích: Khởi tạo ngoại lệ InvalidBidException kèm thông báo lỗi.
   * Lý do: Cung cấp chi tiết nguyên nhân vi phạm giá đặt cho người dùng/hệ thống.
   * Triển khai: Gọi super(message) của lớp Exception.
   */
  public InvalidBidException(String message) {
    super(message);
  }
}
