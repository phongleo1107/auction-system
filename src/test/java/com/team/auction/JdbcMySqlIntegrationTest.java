package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.BidStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.persistence.db.DatabaseConnection;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử tích hợp xác minh dữ liệu bền vững trên MySQL thực tế qua JDBC.
 * Lý do: Đảm bảo tạo User/Item/Auction, đặt giá, Outbid, hoàn tiền và thanh toán đều đồng bộ xuống MySQL.
 * Triển khai: Tự bỏ qua nếu MySQL chưa chạy cục bộ; khi MySQL sẵn sàng, chạy toàn bộ luồng nghiệp vụ và đọc lại từ DB.
 */
class JdbcMySqlIntegrationTest {

  @AfterEach
  void tearDown() {
    DatabaseConnection.resetDefault();
    BidManager.getInstance().reset();
    AuctionManager.getInstance().reset();
    ItemManager.getInstance().reset();
    UserManager.getInstance().reset();
  }

  @Test
  @DisplayName("MySQL Integration: đặt giá, hoàn tiền bị vượt giá và thanh toán bền vững trên DB")
  void testEndToEndMySqlPersistence() {
    DatabaseConnection db = DatabaseConnection.fromConfig();
    assumeTrue(db.testConnection(), "Bỏ qua integration test: MySQL chưa chạy tại " + db.getUrl());

    DatabaseConnection.configureServices(db);
    String suffix = UUID.randomUUID().toString().substring(0, 8);

    User seller = UserManager.getInstance().register(
        "it_seller_" + suffix, "pass123", "it_seller_" + suffix + "@test.local", "Seller", Role.NORMAL);
    User bidder1 = UserManager.getInstance().register(
        "it_b1_" + suffix, "pass123", "it_b1_" + suffix + "@test.local", "Bidder 1", Role.NORMAL);
    User bidder2 = UserManager.getInstance().register(
        "it_b2_" + suffix, "pass123", "it_b2_" + suffix + "@test.local", "Bidder 2", Role.NORMAL);

    UserManager.getInstance().topUp(bidder1.getId(), new BigDecimal("500000"));
    UserManager.getInstance().topUp(bidder2.getId(), new BigDecimal("500000"));

    Item item = ItemManager.getInstance().createItem(
        ItemCategory.ELECTRONICS,
        "Laptop IT " + suffix,
        "Integration test item",
        seller.getId(),
        new BigDecimal("100000"),
        ItemCondition.NEW,
        Map.of("brand", "ThinkPad", "model", "X1", "warrantyMonths", 24));

    LocalDateTime now = LocalDateTime.now();
    Auction auction = AuctionManager.getInstance().createAuction(
        item.getId(),
        seller.getId(),
        new BigDecimal("10000"),
        now.minusMinutes(1),
        now.plusMinutes(20));

    BidManager.getInstance().placeBid(auction.getId(), bidder1.getId(), new BigDecimal("100000"));
    BidManager.getInstance().placeBid(auction.getId(), bidder2.getId(), new BigDecimal("120000"));

    // Đọc lại từ MySQL để xác nhận đồng bộ số dư, lịch sử bid và trạng thái OUTBID
    User reloadedB1 = UserManager.getInstance().findById(bidder1.getId()).orElseThrow();
    User reloadedB2 = UserManager.getInstance().findById(bidder2.getId()).orElseThrow();
    assertEquals(0, new BigDecimal("500000").compareTo(reloadedB1.getBalance()));
    assertEquals(0, new BigDecimal("380000").compareTo(reloadedB2.getBalance()));

    List<BidTransaction> history = BidManager.getInstance().getBidHistory(auction.getId());
    assertEquals(2, history.size());
    assertEquals(BidStatus.OUTBID, history.get(0).getStatus());
    assertEquals(BidStatus.VALID, history.get(1).getStatus());

    AuctionManager.getInstance().closeAuction(auction.getId(), seller.getId(), false);
    AuctionManager.getInstance().payAuction(auction.getId(), bidder2.getId());

    Auction reloadedAuction = AuctionManager.getInstance().findById(auction.getId()).orElseThrow();
    User reloadedSeller = UserManager.getInstance().findById(seller.getId()).orElseThrow();
    assertEquals(AuctionStatus.PAID, reloadedAuction.getStatus());
    assertEquals(0, new BigDecimal("120000").compareTo(reloadedSeller.getRevenue()));
    assertTrue(ItemManager.getInstance().findById(item.getId()).isPresent());

    // Dọn dẹp dữ liệu test để không làm bẩn auction_db thật
    db.withConnectionVoid(conn -> {
      try (var st = conn.createStatement()) {
        st.executeUpdate("DELETE FROM bid_transactions WHERE auction_id = '" + auction.getId() + "'");
        st.executeUpdate("DELETE FROM auctions WHERE id = '" + auction.getId() + "'");
        st.executeUpdate("DELETE FROM items WHERE id = '" + item.getId() + "'");
        st.executeUpdate("DELETE FROM users WHERE id IN ('"
            + seller.getId() + "', '" + bidder1.getId() + "', '" + bidder2.getId() + "')");
      }
    });
  }
}
