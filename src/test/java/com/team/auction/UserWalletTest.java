package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.security.PasswordEncoder;
import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho ví tiền, xác thực mật khẩu và tính an toàn luồng trên User.
 * Lý do: Xác nhận tryReserve/release/addRevenue giữ đúng bất biến BigDecimal và không race condition.
 * Triển khai: Chạy cả kịch bản đơn luồng (biên lỗi, toString) và 50 luồng song song gọi tryReserve.
 */
class UserWalletTest {

  /** Kiểm tra tryReserve, release, addRevenue và hasEnoughBalance cập nhật số dư/doanh thu đúng. */
  @Test
  @DisplayName("Tạm giữ, hoàn trả số dư và cộng doanh thu hoạt động chính xác với BigDecimal")
  void testWalletOperationsUpdateBalanceAndRevenue() {
    User user = new User("bob", "hash", "salt", "bob@gmail.com", "Bob", Role.NORMAL);
    user.setBalance(new BigDecimal("1000000"));

    assertTrue(user.hasEnoughBalance(new BigDecimal("1000000")));
    assertFalse(user.hasEnoughBalance(new BigDecimal("1000001")));
    assertFalse(user.hasEnoughBalance(null));
    assertFalse(user.hasEnoughBalance(new BigDecimal("-1")));

    assertTrue(user.tryReserve(new BigDecimal("600000")));
    assertEquals(0, new BigDecimal("400000").compareTo(user.getBalance()));

    assertFalse(user.tryReserve(new BigDecimal("500000")));
    assertEquals(0, new BigDecimal("400000").compareTo(user.getBalance()));

    user.release(new BigDecimal("600000"));
    assertEquals(0, new BigDecimal("1000000").compareTo(user.getBalance()));

    user.addRevenue(new BigDecimal("2500000"));
    assertEquals(0, new BigDecimal("2500000").compareTo(user.getRevenue()));
  }

  /** Kiểm tra các giá trị âm/null bị chặn ở tryReserve, release, addRevenue, setBalance, setRevenue. */
  @Test
  @DisplayName("Chặn số tiền âm/null và giữ mặc định an toàn cho Role/UserStatus")
  void testValidationAndNullSafeSetters() {
    User user = new User("alice", "hash", "salt", "alice@gmail.com", "Alice", Role.NORMAL);

    assertThrows(IllegalArgumentException.class, () -> user.tryReserve(null));
    assertThrows(IllegalArgumentException.class, () -> user.tryReserve(BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> user.tryReserve(new BigDecimal("-50")));
    assertThrows(IllegalArgumentException.class, () -> user.release(null));
    assertThrows(IllegalArgumentException.class, () -> user.release(BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> user.addRevenue(null));
    assertThrows(IllegalArgumentException.class, () -> user.addRevenue(new BigDecimal("-1")));
    assertThrows(IllegalArgumentException.class, () -> user.setBalance(null));
    assertThrows(IllegalArgumentException.class, () -> user.setBalance(new BigDecimal("-1")));
    assertThrows(IllegalArgumentException.class, () -> user.setRevenue(null));
    assertThrows(IllegalArgumentException.class, () -> user.setRevenue(new BigDecimal("-1")));

    user.setRole(null);
    user.setStatus(null);
    assertEquals(Role.NORMAL, user.getRole());
    assertEquals(UserStatus.ACTIVE, user.getStatus());
    assertTrue(user.isActive());

    user.setStatus(UserStatus.BANNED);
    assertFalse(user.isActive());
  }

  /** Kiểm tra checkPassword xác thực đúng và toString không làm lộ passwordHash hoặc passwordSalt. */
  @Test
  @DisplayName("checkPassword xác thực đúng mật khẩu và toString không lộ hash/salt")
  void testCheckPasswordAndSafeToString() {
    String salt = PasswordEncoder.generateSalt();
    String hash = PasswordEncoder.hash("secret123", salt);
    User user = new User("toan", hash, salt, "toan@gmail.com", "Nguyễn Văn Toàn", Role.NORMAL);

    assertTrue(user.checkPassword("secret123"));
    assertFalse(user.checkPassword("wrongPass"));
    assertFalse(user.checkPassword(null));

    String rendered = user.toString();
    assertTrue(rendered.contains("toan"));
    assertFalse(rendered.contains(hash));
    assertFalse(rendered.contains(salt));
  }

  /** Kiểm tra 50 luồng đồng thời gọi tryReserve chỉ cho tối đa 10 lượt thành công và số dư về 0. */
  @Test
  @DisplayName("50 luồng song song gọi tryReserve giữ bất biến số dư không âm")
  void testConcurrentTryReservePreservesBalanceInvariant() throws InterruptedException {
    User user = new User("carol", "hash", "salt", "carol@gmail.com", "Carol", Role.NORMAL);
    user.setBalance(new BigDecimal("1000"));
    BigDecimal reserveEach = new BigDecimal("100");

    int threadCount = 50;
    ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    CountDownLatch ready = new CountDownLatch(threadCount);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(threadCount);
    AtomicInteger successCount = new AtomicInteger(0);

    for (int i = 0; i < threadCount; i++) {
      executor.submit(() -> {
        ready.countDown();
        try {
          start.await();
          if (user.tryReserve(reserveEach)) {
            successCount.incrementAndGet();
          }
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } finally {
          done.countDown();
        }
      });
    }

    ready.await();
    start.countDown();
    assertTrue(done.await(5, TimeUnit.SECONDS));
    executor.shutdown();

    assertEquals(10, successCount.get());
    assertEquals(0, BigDecimal.ZERO.compareTo(user.getBalance()));
  }
}
