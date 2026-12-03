package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.Role;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho DataSeeder khi khởi tạo dữ liệu mẫu In-Memory.
 * Lý do: Xác nhận hệ thống nạp đúng 3 tài khoản, 3 loại sản phẩm, 3 phiên đấu giá và không trùng lặp.
 * Triển khai: Reset các Singleton manager trước mỗi test và kiểm tra đầy đủ mật khẩu, số dư, trạng thái phiên.
 */
class DataSeederTest {

  /** Đặt lại UserManager, ItemManager và AuctionManager về trạng thái rỗng trước mỗi test. */
  @BeforeEach
  void resetManagers() {
    UserManager.getInstance().reset();
    ItemManager.getInstance().reset();
    AuctionManager.getInstance().reset();
  }

  /** Kiểm tra DataSeeder nạp đủ admin, alice, bob với mật khẩu đã băm và số dư đúng kỳ vọng. */
  @Test
  @DisplayName("DataSeeder nạp đủ 3 tài khoản mẫu kèm mật khẩu băm và số dư khởi tạo")
  void testSeedUsersWithHashedPasswordsAndBalances() {
    DataSeeder.run();

    List<User> users = UserManager.getInstance().findAll();
    assertEquals(3, users.size());

    User admin = users.stream().filter(u -> "admin".equals(u.getUsername())).findFirst().orElse(null);
    User alice = users.stream().filter(u -> "alice".equals(u.getUsername())).findFirst().orElse(null);
    User bob = users.stream().filter(u -> "bob".equals(u.getUsername())).findFirst().orElse(null);

    assertNotNull(admin);
    assertNotNull(alice);
    assertNotNull(bob);
    assertEquals(Role.ADMIN, admin.getRole());
    assertEquals(Role.NORMAL, alice.getRole());
    assertEquals(Role.NORMAL, bob.getRole());
    assertTrue(admin.checkPassword("admin123"));
    assertTrue(alice.checkPassword("alice123"));
    assertTrue(bob.checkPassword("bob123"));
    assertTrue(alice.getBalance().compareTo(BigDecimal.ZERO) > 0);
    assertTrue(bob.getBalance().compareTo(BigDecimal.ZERO) > 0);
  }

  /** Kiểm tra DataSeeder nạp đủ 3 lớp con Item, 3 phiên (2 RUNNING, 1 PENDING) và đảm bảo idempotent. */
  @Test
  @DisplayName("DataSeeder nạp đủ 3 danh mục Item, 3 phiên đấu giá và bỏ qua khi gọi lặp lại")
  void testSeedItemsAuctionsAndIdempotency() {
    DataSeeder.run();

    User alice = UserManager.getInstance().findAll().stream()
        .filter(u -> "alice".equals(u.getUsername()))
        .findFirst()
        .orElseThrow();

    List<Item> aliceItems = ItemManager.getInstance().findBySellerId(alice.getId());
    assertEquals(3, aliceItems.size());
    assertTrue(aliceItems.stream().anyMatch(Electronics.class::isInstance));
    assertTrue(aliceItems.stream().anyMatch(Art.class::isInstance));
    assertTrue(aliceItems.stream().anyMatch(Vehicle.class::isInstance));

    List<Auction> auctions = AuctionManager.getInstance().getSellerAuctions(alice.getId());
    assertEquals(3, auctions.size());
    long running = auctions.stream().filter(a -> a.getStatus() == AuctionStatus.RUNNING).count();
    long pending = auctions.stream().filter(a -> a.getStatus() == AuctionStatus.PENDING).count();
    assertEquals(2, running);
    assertEquals(1, pending);

    DataSeeder.run();
    assertEquals(3, UserManager.getInstance().count());
    assertEquals(3, ItemManager.getInstance().count());
    assertEquals(3, AuctionManager.getInstance().count());
  }
}
