package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.config.AppConfig;
import com.team.auction.security.PasswordEncoder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị toàn diện cho PasswordEncoder và cấu hình mặc định trong AppConfig.
 * Lý do: Đảm bảo cơ chế sinh salt, băm SHA-256, xác thực mật khẩu và thông số Server luôn đúng chuẩn.
 * Triển khai: Kiểm tra độ dài hex, tính duy nhất của salt, các biên null/rỗng và hằng số AppConfig.
 */
class PasswordEncoderTest {

  /** Kiểm tra generateSalt() sinh chuỗi hex 32 ký tự và khác nhau ở mỗi lần gọi. */
  @Test
  @DisplayName("generateSalt sinh chuỗi hex 32 ký tự ngẫu nhiên không trùng lặp")
  void testGenerateSaltProducesUniqueHex32() {
    String salt1 = PasswordEncoder.generateSalt();
    String salt2 = PasswordEncoder.generateSalt();

    assertEquals(32, salt1.length());
    assertEquals(32, salt2.length());
    assertTrue(salt1.matches("^[0-9a-f]{32}$"));
    assertNotEquals(salt1, salt2);
  }

  /** Kiểm tra hash() ổn định với cùng salt, khác nhau khi đổi salt và chặn đầu vào null/rỗng. */
  @Test
  @DisplayName("hash băm SHA-256 ổn định theo salt và chặn tham số null/rỗng")
  void testHashDeterminismAndValidation() {
    String salt1 = PasswordEncoder.generateSalt();
    String salt2 = PasswordEncoder.generateSalt();

    String hash1 = PasswordEncoder.hash("admin123", salt1);
    String hash1Again = PasswordEncoder.hash("admin123", salt1);
    String hash2 = PasswordEncoder.hash("admin123", salt2);

    assertEquals(64, hash1.length());
    assertTrue(hash1.matches("^[0-9a-f]{64}$"));
    assertEquals(hash1, hash1Again);
    assertNotEquals(hash1, hash2);

    assertThrows(IllegalArgumentException.class, () -> PasswordEncoder.hash(null, salt1));
    assertThrows(IllegalArgumentException.class, () -> PasswordEncoder.hash("admin123", null));
    assertThrows(IllegalArgumentException.class, () -> PasswordEncoder.hash("admin123", "   "));
  }

  /** Kiểm tra verify() trả về true khi khớp và false với mật khẩu sai, salt sai hoặc tham số null/rỗng. */
  @Test
  @DisplayName("verify xác thực chính xác mật khẩu đúng và từ chối mọi trường hợp sai/null")
  void testVerifyValidAndInvalidInputs() {
    String salt1 = PasswordEncoder.generateSalt();
    String salt2 = PasswordEncoder.generateSalt();
    String storedHash = PasswordEncoder.hash("alice123", salt1);

    assertTrue(PasswordEncoder.verify("alice123", salt1, storedHash));
    assertFalse(PasswordEncoder.verify("wrongPass", salt1, storedHash));
    assertFalse(PasswordEncoder.verify("alice123", salt2, storedHash));
    assertFalse(PasswordEncoder.verify("alice123", salt1, "0".repeat(64)));
    assertFalse(PasswordEncoder.verify(null, salt1, storedHash));
    assertFalse(PasswordEncoder.verify("alice123", null, storedHash));
    assertFalse(PasswordEncoder.verify("alice123", " ", storedHash));
    assertFalse(PasswordEncoder.verify("alice123", salt1, null));
    assertFalse(PasswordEncoder.verify("alice123", salt1, " "));
  }

  /** Kiểm tra các hằng số cấu hình mặc định và cổng TCP trong AppConfig. */
  @Test
  @DisplayName("AppConfig giữ đúng các hằng số Server và Anti-Sniping mặc định")
  void testAppConfigDefaults() {
    assertEquals(8888, AppConfig.SERVER_PORT);
    assertEquals(32, AppConfig.SERVER_MAX_THREADS);
    assertEquals(30, AppConfig.SNIPING_THRESHOLD_SECONDS);
    assertEquals(60, AppConfig.SNIPING_EXTENSION_SECONDS);
    assertEquals(1L, AppConfig.LIFECYCLE_TICK_SECONDS);
    assertTrue(AppConfig.getServerPort() > 0);
  }
}
