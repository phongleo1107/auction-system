package com.team.auction.bootstrap;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.persistence.dao.InMemoryUserDao;
import com.team.auction.persistence.dao.UserDao;
import com.team.auction.security.PasswordEncoder;
import com.team.auction.service.UserManager;
import com.team.auction.util.AppLogger;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Mục tiêu: Khởi tạo dữ liệu mẫu khi Server bắt đầu chạy với bộ nhớ In-Memory trống.
 * Lý do: Giúp demo ngay tài khoản admin, alice, bob kèm mật khẩu đã băm và số dư ban đầu.
 * Triển khai: Đảm bảo idempotent theo UserManager.count(); phần nạp item và phiên mẫu sẽ bổ sung tiếp.
 */
public final class DataSeeder {

  private static final Logger LOGGER = AppLogger.get(DataSeeder.class);

  private static final BigDecimal ALICE_INITIAL_BALANCE = new BigDecimal("20000000");
  private static final BigDecimal BOB_INITIAL_BALANCE = new BigDecimal("50000000");

  /** Ngăn khởi tạo trực tiếp lớp tiện ích nạp dữ liệu mẫu. */
  private DataSeeder() {}

  /** Chạy quy trình nạp dữ liệu mẫu khi khởi động Server (an toàn khi gọi nhiều lần). */
  public static void run() {
    UserManager userManager = UserManager.getInstance();
    if (userManager.count() > 0) {
      LOGGER.info("Bỏ qua DataSeeder vì hệ thống đã có dữ liệu người dùng");
      return;
    }

    LOGGER.info("Bắt đầu nạp tài khoản mẫu cho hệ thống đấu giá...");
    seedUsers(userManager);
    LOGGER.info(() -> String.format("Đã nạp xong %d tài khoản mẫu", userManager.count()));
  }

  /** Nạp 3 tài khoản mẫu (admin, alice, bob) kèm mật khẩu đã băm và số dư ban đầu. */
  private static Map<String, User> seedUsers(UserManager userManager) {
    UserDao userDao = new InMemoryUserDao();
    User admin = buildHashedUser(
        "admin", "admin123", "admin@auction.local", "Quản trị viên", Role.ADMIN, BigDecimal.ZERO);
    User alice = buildHashedUser(
        "alice", "alice123", "alice@auction.local", "Alice (Seller)", Role.NORMAL,
        ALICE_INITIAL_BALANCE);
    User bob = buildHashedUser(
        "bob", "bob123", "bob@auction.local", "Bob (Bidder)", Role.NORMAL, BOB_INITIAL_BALANCE);

    userDao.save(admin);
    userDao.save(alice);
    userDao.save(bob);
    userManager.setUserDao(userDao);

    Map<String, User> seeded = new HashMap<>();
    seeded.put("admin", admin);
    seeded.put("alice", alice);
    seeded.put("bob", bob);
    return seeded;
  }

  /** Tạo đối tượng User hoàn chỉnh với mật khẩu đã băm kèm salt ngẫu nhiên và số dư ban đầu. */
  private static User buildHashedUser(String username, String rawPassword, String email,
      String fullName, Role role, BigDecimal initialBalance) {
    String salt = PasswordEncoder.generateSalt();
    String hash = PasswordEncoder.hash(rawPassword, salt);
    User user = new User(username, hash, salt, email, fullName, role);
    user.setBalance(initialBalance);
    return user;
  }
}
