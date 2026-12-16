package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.Role;
import com.team.auction.persistence.db.DatabaseConnection;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho DataSeeder khi khởi tạo dữ liệu mẫu In-Memory.
 * Lý do: Xác nhận hệ thống nạp đúng 3 tài khoản, 3 loại sản phẩm, 3 phiên đấu giá và không trùng lặp.
 * Triển khai: Reset các Singleton manager trước mỗi test và kiểm tra đầy đủ mật khẩu, số dư, trạng thái phiên.
 */
class DataSeederTest {

  /** Đặt lại DatabaseConnection, UserManager, ItemManager và AuctionManager về trạng thái sạch. */
  @BeforeEach
  @AfterEach
  void resetManagers() {
    DatabaseConnection.resetDefault();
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
    for (Item seededItem : aliceItems) {
      assertNotNull(seededItem.getImageUrl());
      assertEquals(seededItem.getImageUrl(), ItemManager.getInstance().getImageUrl(seededItem.getId()));
    }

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

  /** Kiểm tra schema.sql, docker-compose.yml, .env.example và DataSeeder.run() idempotent trên JDBC MySQL. */
  @Test
  @DisplayName("Schema MySQL đầy đủ 5 bảng chuẩn và DataSeeder hoạt động idempotent ở chế độ JDBC")
  void testSchemaFilesAndIdempotentJdbcSeeding() throws SQLException {
    assertTrue(Files.isRegularFile(Path.of("src/main/resources/sql/schema.sql")));
    assertTrue(Files.isRegularFile(Path.of("docker-compose.yml")));
    assertTrue(Files.isRegularFile(Path.of(".env.example")));

    List<String> ddl = DataSeeder.loadTableDdlStatements();
    assertEquals(5, ddl.size());
    String joinedDdl = String.join("\n", ddl);
    assertTrue(joinedDdl.contains("CREATE TABLE IF NOT EXISTS users"));
    assertTrue(joinedDdl.contains("CREATE TABLE IF NOT EXISTS items"));
    assertTrue(joinedDdl.contains("attributes JSON"));
    assertTrue(joinedDdl.contains("image_url"));
    assertTrue(joinedDdl.contains("CREATE TABLE IF NOT EXISTS auctions"));
    assertTrue(joinedDdl.contains("CREATE TABLE IF NOT EXISTS bid_transactions"));
    assertTrue(joinedDdl.contains("CREATE TABLE IF NOT EXISTS auto_bids"));
    assertTrue(joinedDdl.contains("step DECIMAL(18, 2)"));

    Connection conn = mock(Connection.class);
    Statement stmt = mock(Statement.class);
    PreparedStatement countPs = mock(PreparedStatement.class);
    ResultSet countRs = mock(ResultSet.class);
    PreparedStatement userPs = mock(PreparedStatement.class);
    ResultSet userRs = mock(ResultSet.class);
    PreparedStatement imgPs = mock(PreparedStatement.class);
    ResultSet imgRs = mock(ResultSet.class);

    when(conn.getAutoCommit()).thenReturn(true);
    when(conn.createStatement()).thenReturn(stmt);
    when(conn.prepareStatement(anyString())).thenAnswer(inv -> {
      String sql = inv.getArgument(0);
      if (sql.contains("SELECT COUNT(*) FROM users")) {
        return countPs;
      }
      if (sql.contains("FROM users ORDER BY")) {
        return userPs;
      }
      if (sql.contains("SELECT id, image_url FROM items")) {
        return imgPs;
      }
      PreparedStatement defaultPs = mock(PreparedStatement.class);
      ResultSet emptyRs = mock(ResultSet.class);
      when(defaultPs.executeQuery()).thenReturn(emptyRs);
      return defaultPs;
    });
    when(countPs.executeQuery()).thenReturn(countRs);
    when(countRs.next()).thenReturn(true);
    when(countRs.getInt(1)).thenReturn(3);
    when(userPs.executeQuery()).thenReturn(userRs);
    when(userRs.next()).thenReturn(true, true, true, false);
    when(userRs.getString("id")).thenReturn("u-1", "u-2", "u-3");
    when(userRs.getString("username")).thenReturn("admin", "alice", "bob");
    when(userRs.getString("password_hash")).thenReturn("h");
    when(userRs.getString("password_salt")).thenReturn("s");
    when(userRs.getString("email")).thenReturn("admin@auction.local", "alice@auction.local", "bob@auction.local");
    when(userRs.getString("full_name")).thenReturn("Admin", "Alice", "Bob");
    when(userRs.getString("role")).thenReturn("ADMIN", "NORMAL", "NORMAL");
    when(userRs.getString("status")).thenReturn("ACTIVE");
    when(userRs.getBigDecimal("balance")).thenReturn(BigDecimal.ZERO);
    when(userRs.getBigDecimal("revenue")).thenReturn(BigDecimal.ZERO);
    when(imgPs.executeQuery()).thenReturn(imgRs);
    when(imgRs.next()).thenReturn(true, false);
    when(imgRs.getString("id")).thenReturn("item-db-1");
    when(imgRs.getString("image_url")).thenReturn("images/item_iphone.png");

    DatabaseConnection mockDb = new DatabaseConnection("jdbc:mysql://mock:3306/auction_db", "u", "p") {
      @Override
      public Connection openConnection() {
        return conn;
      }
    };
    DatabaseConnection.configureServices(mockDb);

    DataSeeder.run();

    verify(conn).createStatement();
    assertEquals("images/item_iphone.png", ItemManager.getInstance().getImageUrl("item-db-1"));
  }
}
