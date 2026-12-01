package com.team.auction.security;

/**
 * Mục tiêu: Mã hóa và kiểm tra mật khẩu người dùng bằng thuật toán băm kèm salt.
 * Lý do: Không lưu mật khẩu dạng văn bản thuần trong bộ nhớ hoặc log.
 * Triển khai: TODO triển khai SHA-256 + salt ngẫu nhiên và hàm verify().
 */
public final class PasswordEncoder {

  /** Ngăn khởi tạo trực tiếp lớp tiện ích mã hóa mật khẩu. */
  private PasswordEncoder() {}

  /** Sinh chuỗi salt ngẫu nhiên cho mật khẩu mới. */
  public static String generateSalt() {
    throw new UnsupportedOperationException("TODO: Sinh salt ngẫu nhiên");
  }

  /** Băm mật khẩu thô kết hợp với salt. */
  public static String hash(String rawPassword, String salt) {
    throw new UnsupportedOperationException("TODO: Băm mật khẩu với salt");
  }

  /** Kiểm tra mật khẩu nhập vào có khớp với chuỗi băm đã lưu hay không. */
  public static boolean verify(String rawPassword, String salt, String storedHash) {
    throw new UnsupportedOperationException("TODO: Xác thực mật khẩu với salt và hash");
  }
}
