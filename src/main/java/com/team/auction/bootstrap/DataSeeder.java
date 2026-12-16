package com.team.auction.bootstrap;

import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.persistence.db.DatabaseConnection;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import com.team.auction.util.AppLogger;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Mục tiêu: Khởi tạo bảng schema (nếu cần) và nạp dữ liệu mẫu idempotent vào MySQL hoặc In-Memory khi Server khởi động.
 * Lý do: Giúp demo ngay tài khoản admin, alice, bob, 3 sản phẩm kèm ảnh minh họa và 3 phiên đấu giá mẫu mà không bị trùng dữ liệu.
 * Triển khai: Đảm bảo bảng MySQL sẵn sàng từ sql/schema.sql, kiểm tra UserManager.count() và bọc toàn bộ quá trình seed trong Transaction JDBC.
 */
public final class DataSeeder {

  /** Đường dẫn tài nguyên SQL khởi tạo schema MySQL trong classpath. */
  public static final String SCHEMA_RESOURCE_PATH = "/sql/schema.sql";

  private static final Logger LOGGER = AppLogger.get(DataSeeder.class);

  private static final BigDecimal ALICE_INITIAL_BALANCE = new BigDecimal("20000000");
  private static final BigDecimal BOB_INITIAL_BALANCE = new BigDecimal("50000000");

  private static final String PHONE_IMAGE_URL = "images/item_iphone.png";
  private static final String PAINTING_IMAGE_URL = "images/item_painting.png";
  private static final String CAR_IMAGE_URL = "images/item_camry.png";

  /** Ngăn khởi tạo trực tiếp lớp tiện ích nạp dữ liệu mẫu. */
  private DataSeeder() {}

  /** Chạy quy trình nạp dữ liệu mẫu khi khởi động Server (an toàn luồng, hỗ trợ MySQL Transaction và idempotent). */
  public static synchronized void run() {
    ensureMySqlSchemaIfNeeded();

    UserManager userManager = UserManager.getInstance();
    ItemManager itemManager = ItemManager.getInstance();
    AuctionManager auctionManager = AuctionManager.getInstance();

    List<User> existingUsers = userManager.findAll();
    boolean hasAllSampleUsers = containsUsername(existingUsers, "admin")
        && containsUsername(existingUsers, "alice")
        && containsUsername(existingUsers, "bob");
    if (hasAllSampleUsers) {
      syncItemImagesFromMySql(itemManager);
      LOGGER.info("Bỏ qua DataSeeder vì hệ thống đã có tài khoản mẫu");
      return;
    }

    LOGGER.info("Bắt đầu nạp dữ liệu mẫu cho hệ thống đấu giá...");
    DatabaseConnection.runInTransactionIfEnabled(() -> {
      Map<String, User> users = seedUsers(userManager);
      User alice = users.get("alice");
      if (alice != null && itemManager.findBySellerId(alice.getId()).isEmpty()) {
        Map<String, Item> items = seedItems(itemManager, alice);
        seedAuctions(auctionManager, alice, items);
      }
    });
    LOGGER.info(() -> String.format(
        "Đã nạp xong dữ liệu mẫu: %d user, %d item, %d auction",
        userManager.count(),
        itemManager.count(),
        auctionManager.count()));
  }

  /** Đọc và tách danh sách các câu lệnh CREATE TABLE từ tệp tài nguyên /sql/schema.sql. */
  public static List<String> loadTableDdlStatements() {
    InputStream in = DataSeeder.class.getResourceAsStream(SCHEMA_RESOURCE_PATH);
    if (in == null) {
      return List.of();
    }
    StringBuilder cleaned = new StringBuilder();
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("--")) {
          continue;
        }
        cleaned.append(line).append('\n');
      }
    } catch (IOException e) {
      LOGGER.warning("Không thể đọc tệp schema.sql từ classpath: " + e.getMessage());
      return List.of();
    }

    List<String> ddlStatements = new ArrayList<>();
    for (String rawStmt : cleaned.toString().split(";")) {
      String stmt = rawStmt.trim();
      if (stmt.isEmpty()) {
        continue;
      }
      String upper = stmt.toUpperCase(Locale.ROOT);
      if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) {
        continue;
      }
      ddlStatements.add(stmt);
    }
    return List.copyOf(ddlStatements);
  }

  /** Đảm bảo 5 bảng MySQL đã tồn tại trước khi kiểm tra count() hoặc seed dữ liệu ở chế độ JDBC. */
  private static void ensureMySqlSchemaIfNeeded() {
    if (!DatabaseConnection.isJdbcEnabled()) {
      return;
    }
    List<String> statements = loadTableDdlStatements();
    if (statements.isEmpty()) {
      return;
    }
    DatabaseConnection.getDefault().withConnectionVoid(conn -> {
      try (Statement stmt = conn.createStatement()) {
        if (stmt == null) {
          return;
        }
        for (String ddl : statements) {
          stmt.execute(ddl);
        }
      }
    });
  }

  /** Khôi phục bộ đệm imageUrl trên ItemManager từ cột image_url của MySQL khi Server khởi động lại. */
  private static void syncItemImagesFromMySql(ItemManager itemManager) {
    if (!DatabaseConnection.isJdbcEnabled()) {
      return;
    }
    String sql = "SELECT id, image_url FROM items WHERE image_url IS NOT NULL";
    DatabaseConnection.getDefault().withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        if (ps == null) {
          return;
        }
        try (ResultSet rs = ps.executeQuery()) {
          if (rs == null) {
            return;
          }
          while (rs.next()) {
            String id = rs.getString("id");
            String imageUrl = rs.getString("image_url");
            if (id != null && imageUrl != null && !imageUrl.isBlank()) {
              itemManager.setImageUrl(id, imageUrl);
            }
          }
        }
      }
    });
  }

  /** Nạp 3 tài khoản mẫu (admin, alice, bob) qua UserManager.register và nạp số dư qua topUp (idempotent). */
  private static Map<String, User> seedUsers(UserManager userManager) {
    User admin = ensureSampleUser(
        userManager, "admin", "admin123", "admin@auction.local", "Quản trị viên", Role.ADMIN, BigDecimal.ZERO);
    User alice = ensureSampleUser(
        userManager, "alice", "alice123", "alice@auction.local", "Alice (Seller)", Role.NORMAL, ALICE_INITIAL_BALANCE);
    User bob = ensureSampleUser(
        userManager, "bob", "bob123", "bob@auction.local", "Bob (Bidder)", Role.NORMAL, BOB_INITIAL_BALANCE);

    Map<String, User> seeded = new HashMap<>();
    seeded.put("admin", admin);
    seeded.put("alice", alice);
    seeded.put("bob", bob);
    return seeded;
  }

  private static User ensureSampleUser(UserManager userManager, String username, String password,
      String email, String fullName, Role role, BigDecimal initialTopUp) {
    return findUserByUsername(userManager, username).orElseGet(() -> {
      User created = userManager.register(username, password, email, fullName, role);
      if (initialTopUp != null && initialTopUp.compareTo(BigDecimal.ZERO) > 0) {
        userManager.topUp(created.getId(), initialTopUp);
      }
      return created;
    });
  }

  private static boolean containsUsername(List<User> users, String username) {
    return users.stream().anyMatch(u -> username.equalsIgnoreCase(u.getUsername()));
  }

  private static java.util.Optional<User> findUserByUsername(UserManager userManager, String username) {
    return userManager.findAll().stream()
        .filter(u -> username.equalsIgnoreCase(u.getUsername()))
        .findFirst();
  }

  /** Nạp 3 sản phẩm mẫu (Electronics, Art, Vehicle) kèm imageUrl cho người bán alice. */
  private static Map<String, Item> seedItems(ItemManager itemManager, User seller) {
    Map<String, Object> phoneAttrs = Map.of(
        ItemFactory.ATTR_BRAND, "Apple",
        ItemFactory.ATTR_MODEL, "iPhone 15 Pro Max",
        ItemFactory.ATTR_WARRANTY_MONTHS, 12);
    Map<String, Object> artAttrs = Map.of(
        ItemFactory.ATTR_ARTIST, "Bùi Xuân Phái",
        ItemFactory.ATTR_YEAR_CREATED, 1985,
        ItemFactory.ATTR_MEDIUM, "Sơn dầu trên canvas");
    Map<String, Object> carAttrs = Map.of(
        ItemFactory.ATTR_MAKE, "Toyota",
        ItemFactory.ATTR_MODEL, "Camry 2.5Q",
        ItemFactory.ATTR_YEAR, 2022,
        ItemFactory.ATTR_MILEAGE_KM, 15000);

    Item phone = itemManager.createItem(
        ItemCategory.ELECTRONICS,
        "iPhone 15 Pro Max 256GB",
        "Máy chính hãng, fullbox, bảo hành 12 tháng",
        seller.getId(),
        new BigDecimal("25000000"),
        ItemCondition.NEW,
        phoneAttrs);
    attachSeededImage(itemManager, phone, PHONE_IMAGE_URL);

    Item painting = itemManager.createItem(
        ItemCategory.ART,
        "Tranh sơn dầu Hà Nội phố",
        "Tác phẩm sơn dầu kích thước 80x120cm",
        seller.getId(),
        new BigDecimal("3000000"),
        ItemCondition.USED,
        artAttrs);
    attachSeededImage(itemManager, painting, PAINTING_IMAGE_URL);

    Item car = itemManager.createItem(
        ItemCategory.VEHICLE,
        "Toyota Camry 2.5Q 2022",
        "Xe một đời chủ, đi 15.000 km, bảo dưỡng đầy đủ",
        seller.getId(),
        new BigDecimal("950000000"),
        ItemCondition.USED,
        carAttrs);
    attachSeededImage(itemManager, car, CAR_IMAGE_URL);

    Map<String, Item> seeded = new HashMap<>();
    seeded.put("phone", phone);
    seeded.put("painting", painting);
    seeded.put("car", car);
    return seeded;
  }

  /** Gắn imageUrl vào Item, ItemManager và đồng bộ cột image_url/attributes xuống bảng items MySQL nếu bật JDBC. */
  private static void attachSeededImage(ItemManager itemManager, Item item, String imageUrl) {
    item.setImageUrl(imageUrl);
    itemManager.setImageUrl(item.getId(), imageUrl);
    if (!DatabaseConnection.isJdbcEnabled()) {
      return;
    }
    String sql = "UPDATE items SET image_url = ?, attributes = attributes_json WHERE id = ?";
    DatabaseConnection.getDefault().withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        if (ps == null) {
          return;
        }
        ps.setString(1, imageUrl);
        ps.setString(2, item.getId());
        ps.executeUpdate();
      }
    });
  }

  /** Tạo các phiên đấu giá mẫu gồm 2 phiên đang chạy (RUNNING) và 1 phiên sắp diễn ra (PENDING). */
  private static void seedAuctions(AuctionManager auctionManager, User seller,
      Map<String, Item> items) {
    LocalDateTime now = LocalDateTime.now();

    auctionManager.createAuction(
        items.get("phone").getId(),
        seller.getId(),
        new BigDecimal("500000"),
        now.minusMinutes(1),
        now.plusMinutes(30));

    auctionManager.createAuction(
        items.get("painting").getId(),
        seller.getId(),
        new BigDecimal("100000"),
        now.minusMinutes(1),
        now.plusMinutes(20));

    auctionManager.createAuction(
        items.get("car").getId(),
        seller.getId(),
        new BigDecimal("5000000"),
        now.plusMinutes(5),
        now.plusMinutes(60));
  }
}
