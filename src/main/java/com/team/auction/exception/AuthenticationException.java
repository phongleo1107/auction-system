package com.team.auction.exception;

/**
 * Mục đích: Ngoại lệ ném ra khi xác thực tài khoản thất bại hoặc người dùng không đủ quyền hạn.
 * Lý do: Đảm bảo tính bảo mật và phân quyền đúng giữa Bidder, Seller và Admin.
 * Triển khai: Kế thừa Exception, nhận thông báo lỗi và gọi super(message).
 */
public class AuthenticationException extends Exception {
  private static final long serialVersionUID = 1L;

  /**
   * Mục đích: Khởi tạo ngoại lệ AuthenticationException kèm thông báo lỗi.
   * Lý do: Cung cấp lý do đăng nhập sai tài khoản/mật khẩu hoặc truy cập trái phép.
   * Triển khai: Gọi super(message) của lớp Exception.
   */
  public AuthenticationException(String message) {
    super(message);
  }
}
