package com.team.auction.bootstrap;

import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import com.team.auction.util.AppLogger;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Mục tiêu: Khởi tạo dữ liệu mẫu khi Server bắt đầu chạy với bộ nhớ In-Memory trống.
 * Lý do: Giúp demo ngay tài khoản admin, alice, bob, 3 sản phẩm thuộc 3 danh mục và 3 phiên đấu giá mẫu.
 * Triển khai: Đảm bảo idempotent theo UserManager.count() và gọi trực tiếp tầng Service (UserManager, ItemManager, AuctionManager).
 */
public final class DataSeeder {

  private static final Logger LOGGER = AppLogger.get(DataSeeder.class);

  private static final BigDecimal ALICE_INITIAL_BALANCE = new BigDecimal("20000000");
  private static final BigDecimal BOB_INITIAL_BALANCE = new BigDecimal("50000000");

  /** Ngăn khởi tạo trực tiếp lớp tiện ích nạp dữ liệu mẫu. */
  private DataSeeder() {}

  /** Chạy quy trình nạp dữ liệu mẫu khi khởi động Server (an toàn luồng và idempotent khi gọi lặp lại). */
  public static synchronized void run() {
    UserManager userManager = UserManager.getInstance();
    if (userManager.count() > 0) {
      LOGGER.info("Bỏ qua DataSeeder vì hệ thống đã có dữ liệu người dùng");
      return;
    }

    LOGGER.info("Bắt đầu nạp dữ liệu mẫu cho hệ thống đấu giá...");
    Map<String, User> users = seedUsers(userManager);
    Map<String, Item> items = seedItems(ItemManager.getInstance(), users.get("alice"));
    seedAuctions(AuctionManager.getInstance(), users.get("alice"), items);
    LOGGER.info(() -> String.format(
        "Đã nạp xong dữ liệu mẫu: %d user, %d item, %d auction",
        userManager.count(),
        ItemManager.getInstance().count(),
        AuctionManager.getInstance().count()));
  }

  /** Nạp 3 tài khoản mẫu (admin, alice, bob) qua UserManager.register và nạp số dư qua topUp. */
  private static Map<String, User> seedUsers(UserManager userManager) {
    User admin = userManager.register(
        "admin", "admin123", "admin@auction.local", "Quản trị viên", Role.ADMIN);
    User alice = userManager.register(
        "alice", "alice123", "alice@auction.local", "Alice (Seller)", Role.NORMAL);
    User bob = userManager.register(
        "bob", "bob123", "bob@auction.local", "Bob (Bidder)", Role.NORMAL);

    userManager.topUp(alice.getId(), ALICE_INITIAL_BALANCE);
    userManager.topUp(bob.getId(), BOB_INITIAL_BALANCE);

    Map<String, User> seeded = new HashMap<>();
    seeded.put("admin", admin);
    seeded.put("alice", alice);
    seeded.put("bob", bob);
    return seeded;
  }

  /** Nạp 3 sản phẩm mẫu (Electronics, Art, Vehicle) cho người bán alice qua ItemManager. */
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
    Item painting = itemManager.createItem(
        ItemCategory.ART,
        "Tranh sơn dầu Hà Nội phố",
        "Tác phẩm sơn dầu kích thước 80x120cm",
        seller.getId(),
        new BigDecimal("3000000"),
        ItemCondition.USED,
        artAttrs);
    Item car = itemManager.createItem(
        ItemCategory.VEHICLE,
        "Toyota Camry 2.5Q 2022",
        "Xe một đời chủ, đi 15.000 km, bảo dưỡng đầy đủ",
        seller.getId(),
        new BigDecimal("950000000"),
        ItemCondition.USED,
        carAttrs);

    Map<String, Item> seeded = new HashMap<>();
    seeded.put("phone", phone);
    seeded.put("painting", painting);
    seeded.put("car", car);
    return seeded;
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
