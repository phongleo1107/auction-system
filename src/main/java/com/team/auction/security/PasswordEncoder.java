package com.team.auction.security;

/**
 * Mục tiêu: Mã hóa và kiểm tra mật khẩu người dùng bằng thuật toán băm kèm salt.
 * Lý do: Không lưu mật khẩu dạng văn bản thuần trong bộ nhớ hoặc log.
 * Triển khai: TODO triển khai SHA-256 + salt ngẫu nhiên và hàm verify().
 */
public final class PasswordEncoder {

  private PasswordEncoder() {}

  /**
   * Mục tiêu: Sinh chuỗi salt ngẫu nhiên cho mật khẩu mới.
   * Lý do: Chống tấn công từ điển khi băm mật khẩu.
   * Triển khai: TODO sinh mảng byte ngẫu nhiên bằng SecureRandom và mã hóa Base64/Hex.
   */
  public static String generateSalt() {
    throw new UnsupportedOperationException("TODO: Sinh salt ngẫu nhiên");
  }

  /**
   * Mục tiêu: Băm mật khẩu thô cùng với salt.
   * Lý do: Lưu trữ giá trị băm an toàn thay cho mật khẩu gốc.
   * Triển khai: TODO băm SHA-256 kết hợp salt và mật khẩu.
   */
  public static String hash(String rawPassword, String salt) {
    throw new UnsupportedOperationException("TODO: Băm mật khẩu với salt");
  }

  /**
   * Mục tiêu: Kiểm tra mật khẩu nhập vào có khớp với bản băm đã lưu không.
   * Lý do: Phục vụ xác thực đăng nhập và đổi mật khẩu.
   * Triển khai: TODO băm lại rawPassword với salt rồi so sánh an toàn với storedHash.
   */
  public static boolean verify(String rawPassword, String salt, String storedHash) {
    throw new UnsupportedOperationException("TODO: Xác thực mật khẩu với salt và hash");
  }
}
