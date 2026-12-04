package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.model.exception.UserExisted;
import com.team.auction.model.exception.UserNotFoundException;
import com.team.auction.security.PasswordEncoder;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * Mục tiêu: Kiểm thử đơn vị cho UserManager với JUnit 5 và Mockito.
 * Lý do: Xác nhận đăng ký, validate, đăng nhập, đổi mật khẩu, nạp tiền, khóa/mở khóa và an toàn đa luồng.
 * Triển khai: Mock static PasswordEncoder để tách biệt phụ thuộc khỏi phần việc của thành viên khác.
 */
class UserManagerTest {

  private UserManager userManager;
  private MockedStatic<PasswordEncoder> encoderMock;
  private AtomicInteger saltCounter;

  /** Thiết lập UserManager sạch và mock PasswordEncoder trước mỗi bài test. */
  @BeforeEach
  void setUp() {
    userManager = UserManager.getInstance();
    userManager.reset();
    saltCounter = new AtomicInteger(0);
    encoderMock = Mockito.mockStatic(PasswordEncoder.class);
    encoderMock.when(PasswordEncoder::generateSalt)
        .thenAnswer(inv -> "salt-" + saltCounter.incrementAndGet());
    encoderMock.when(() -> PasswordEncoder.hash(anyString(), anyString()))
        .thenAnswer(inv -> "hash:" + inv.getArgument(0) + ":" + inv.getArgument(1));
    encoderMock.when(() -> PasswordEncoder.verify(anyString(), anyString(), anyString()))
        .thenAnswer(inv -> ("hash:" + inv.getArgument(0) + ":" + inv.getArgument(1))
            .equals(inv.getArgument(2)));
  }

  /** Đóng mock PasswordEncoder và đặt lại UserManager sau mỗi bài test. */
  @AfterEach
  void tearDown() {
    encoderMock.close();
    userManager.reset();
  }

  /** Kiểm tra đăng ký hợp lệ, kiểm tra dữ liệu đầu vào và chống trùng username/email. */
  @Test
  @DisplayName("register: validate email, mật khẩu >= 6 ký tự và chặn trùng username/email")
  void testRegisterValidationAndDuplicates() {
    assertThrows(AuctionException.class,
        () -> userManager.register(" ", "123456", "a@b.com", "A", Role.NORMAL));
    assertThrows(AuctionException.class,
        () -> userManager.register("alice", "12345", "a@b.com", "A", Role.NORMAL));
    assertThrows(AuctionException.class,
        () -> userManager.register("alice", "123456", "not-an-email", "A", Role.NORMAL));

    User alice = userManager.register(" alice ", "secret123", " Alice@Example.com ", " ", null);
    assertEquals("alice", alice.getUsername());
    assertEquals("Alice@Example.com", alice.getEmail());
    assertEquals("alice", alice.getFullName());
    assertEquals(Role.NORMAL, alice.getRole());
    assertEquals(UserStatus.ACTIVE, alice.getStatus());
    assertEquals("salt-1", alice.getPasswordSalt());
    assertEquals("hash:secret123:salt-1", alice.getPasswordHash());
    assertEquals(1, userManager.count());

    assertThrows(UserExisted.class,
        () -> userManager.register("ALICE", "secret123", "other@example.com", "B", Role.NORMAL));
    assertThrows(UserExisted.class,
        () -> userManager.register("bob", "secret123", "alice@example.com", "B", Role.NORMAL));
  }

  /** Kiểm tra đăng nhập thành công, sai mật khẩu và từ chối tài khoản bị khóa. */
  @Test
  @DisplayName("login: xác thực qua PasswordEncoder và chặn tài khoản BANNED")
  void testLoginAndBannedCheck() {
    User bob = userManager.register("bob", "pass123", "bob@example.com", "Bob", Role.NORMAL);

    User loggedIn = userManager.login("  BOB ", "pass123");
    assertEquals(bob.getId(), loggedIn.getId());

    assertThrows(AuthenticationException.class, () -> userManager.login("bob", "wrongpass"));
    assertThrows(AuthenticationException.class, () -> userManager.login("unknown", "pass123"));

    userManager.setBanned(bob.getId(), true);
    assertEquals(UserStatus.BANNED, userManager.findById(bob.getId()).orElseThrow().getStatus());
    assertThrows(AuthenticationException.class, () -> userManager.login("bob", "pass123"));

    userManager.setBanned(bob.getId(), false);
    assertEquals(bob.getId(), userManager.login("bob", "pass123").getId());
  }

  /** Kiểm tra đổi mật khẩu xác minh mật khẩu cũ, sinh salt mới và cập nhật hash. */
  @Test
  @DisplayName("changePassword: kiểm tra mật khẩu cũ, độ dài mật khẩu mới và sinh salt mới")
  void testChangePassword() {
    User alice = userManager.register("alice", "oldpass", "alice@example.com", "Alice", Role.NORMAL);
    String oldSalt = alice.getPasswordSalt();

    assertThrows(AuthenticationException.class,
        () -> userManager.changePassword(alice.getId(), "wrongold", "newpass1"));
    assertThrows(AuctionException.class,
        () -> userManager.changePassword(alice.getId(), "oldpass", "12345"));
    assertThrows(UserNotFoundException.class,
        () -> userManager.changePassword("missing-id", "oldpass", "newpass1"));

    userManager.changePassword(alice.getId(), "oldpass", "newpass1");
    assertNotEquals(oldSalt, alice.getPasswordSalt());
    assertThrows(AuthenticationException.class, () -> userManager.login("alice", "oldpass"));
    assertEquals(alice.getId(), userManager.login("alice", "newpass1").getId());
  }

  /** Kiểm tra nạp tiền hợp lệ, chặn số tiền <= 0 và cộng dồn an toàn khi nhiều luồng nạp đồng thời. */
  @Test
  @DisplayName("topUp: chặn số tiền <= 0 và cộng dồn nguyên tử khi nhiều luồng nạp đồng thời")
  void testTopUpValidationAndConcurrency() throws InterruptedException {
    User alice = userManager.register("alice", "pass123", "alice@example.com", "Alice", Role.NORMAL);

    assertThrows(AuctionException.class, () -> userManager.topUp(alice.getId(), null));
    assertThrows(AuctionException.class, () -> userManager.topUp(alice.getId(), BigDecimal.ZERO));
    assertThrows(AuctionException.class,
        () -> userManager.topUp(alice.getId(), new BigDecimal("-100")));
    assertThrows(UserNotFoundException.class,
        () -> userManager.topUp("missing-id", new BigDecimal("100")));

    int threads = 16;
    ExecutorService executor = Executors.newFixedThreadPool(threads);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(threads);

    for (int i = 0; i < threads; i++) {
      executor.submit(() -> {
        try {
          start.await();
          userManager.topUp(alice.getId(), new BigDecimal("1000"));
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        } finally {
          done.countDown();
        }
      });
    }

    start.countDown();
    assertTrue(done.await(5, TimeUnit.SECONDS));
    executor.shutdown();

    assertEquals(0, new BigDecimal("16000").compareTo(alice.getBalance()));

    userManager.setBanned(alice.getId(), true);
    assertThrows(AuthenticationException.class,
        () -> userManager.topUp(alice.getId(), BigDecimal.ONE));
  }

  /** Kiểm tra không cho phép khóa tài khoản có vai trò ADMIN. */
  @Test
  @DisplayName("setBanned: chặn khóa tài khoản ADMIN và báo lỗi nếu userId không tồn tại")
  void testSetBannedAdminGuard() {
    User admin = userManager.register("admin", "admin123", "admin@example.com", "Admin", Role.ADMIN);

    assertThrows(AuctionException.class, () -> userManager.setBanned(admin.getId(), true));
    assertThrows(UserNotFoundException.class, () -> userManager.setBanned("missing-id", true));
  }
}
