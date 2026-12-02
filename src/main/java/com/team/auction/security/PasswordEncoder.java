package com.team.auction.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Mục tiêu: Mã hóa và kiểm tra mật khẩu người dùng bằng thuật toán SHA-256 kèm salt ngẫu nhiên.
 * Lý do: Không lưu mật khẩu dạng văn bản thuần và tránh trùng mã băm giữa các tài khoản.
 * Triển khai: Dùng SecureRandom sinh salt 16 byte hex, băm SHA-256(salt + rawPassword) và so khớp hằng thời gian.
 */
public final class PasswordEncoder {

  private static final SecureRandom SECURE_RANDOM = new SecureRandom();
  private static final int SALT_BYTE_LENGTH = 16;

  /** Ngăn khởi tạo trực tiếp lớp tiện ích mã hóa mật khẩu. */
  private PasswordEncoder() {}

  /** Sinh chuỗi salt ngẫu nhiên 16 byte biểu diễn dạng hex 32 ký tự cho mật khẩu mới. */
  public static String generateSalt() {
    byte[] saltBytes = new byte[SALT_BYTE_LENGTH];
    SECURE_RANDOM.nextBytes(saltBytes);
    return HexFormat.of().formatHex(saltBytes);
  }

  /** Băm mật khẩu thô kết hợp với salt bằng thuật toán SHA-256. */
  public static String hash(String rawPassword, String salt) {
    if (rawPassword == null || salt == null || salt.isBlank()) {
      throw new IllegalArgumentException("Mật khẩu và salt không được để trống");
    }
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(salt.getBytes(StandardCharsets.UTF_8));
      byte[] hashedBytes = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hashedBytes);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Thuật toán SHA-256 không khả dụng trong JVM", e);
    }
  }

  /** Kiểm tra mật khẩu nhập vào có khớp với chuỗi băm đã lưu bằng so sánh hằng thời gian. */
  public static boolean verify(String rawPassword, String salt, String storedHash) {
    if (rawPassword == null || salt == null || salt.isBlank()
        || storedHash == null || storedHash.isBlank()) {
      return false;
    }
    String computedHash = hash(rawPassword, salt);
    return MessageDigest.isEqual(
        computedHash.getBytes(StandardCharsets.UTF_8),
        storedHash.getBytes(StandardCharsets.UTF_8));
  }
}
