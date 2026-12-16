package com.team.auction.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.client.controller.AdminPanelController;
import com.team.auction.client.controller.AuctionListController;
import com.team.auction.client.controller.BiddingController;
import com.team.auction.client.controller.ProfileController;
import com.team.auction.client.controller.RegisterController;
import com.team.auction.client.controller.SellerDashboardController;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.ProductImageCodec;
import com.team.auction.client.util.ThemeManager;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử các hàm định dạng tiền, kiểm tra hợp lệ form, bộ lọc và ClientModel phía Client.
 * Lý do: Đảm bảo toàn bộ logic thuần của 7 màn hình hoạt động chính xác mà không phụ thuộc JavaFX Toolkit.
 * Triển khai: Sử dụng JUnit 5 kiểm tra MoneyInputFormatter, Validators, Filters, Penalty 40% và ClientModel.
 */
class ClientValidationAndFormatTest {

  @AfterEach
  void tearDown() {
    ClientModel.getInstance().clearSession();
  }

  @Test
  void moneyInputFormatterFormatsAndParsesCorrectly() {
    assertEquals("1,000,000", MoneyInputFormatter.formatDigits("1000000"));
    assertEquals("1,500,000", MoneyInputFormatter.formatDigits("001500000abc"));
    assertEquals("", MoneyInputFormatter.formatDigits("abc"));
    assertEquals(new BigDecimal("25000000"), MoneyInputFormatter.parseAmount("25,000,000"));
    assertNull(MoneyInputFormatter.parseAmount(""));
    assertEquals("1,000,000 VNĐ", MoneyInputFormatter.formatCommaVnd(new BigDecimal("1000000")));
  }

  @Test
  void registerValidationChecksEmailPasswordAndBalance() {
    assertTrue(RegisterController.isValidEmail("tu@gmail.com"));
    assertFalse(RegisterController.isValidEmail("khong-phai-email"));

    assertNull(RegisterController.validateBasicInfo("Nguyen Dinh Tu", "dinhtu", "tu@gmail.com"));
    assertNotNull(RegisterController.validateBasicInfo("", "dinhtu", "tu@gmail.com"));
    assertNotNull(RegisterController.validateBasicInfo("Tu", "dinh tu", "tu@gmail.com"));

    assertNull(RegisterController.validatePasswordAndBalance("123456", "1,000,000"));
    assertNotNull(RegisterController.validatePasswordAndBalance("12345", "1,000,000"));
    assertNotNull(RegisterController.validatePasswordAndBalance("123456", "0"));
  }

  @Test
  void profileValidationChecksUpdateAndPasswordChange() {
    assertNull(ProfileController.validateProfileUpdate("Nguyen Dinh Tu", "tu@gmail.com"));
    assertNotNull(ProfileController.validateProfileUpdate("", "tu@gmail.com"));

    assertNull(ProfileController.validatePasswordChange("old123", "new1234", "new1234"));
    assertNotNull(ProfileController.validatePasswordChange("old123", "old123", "old123"));
    assertNotNull(ProfileController.validatePasswordChange("old123", "new1234", "diff123"));
    assertEquals("Quản trị viên", ProfileController.formatRoleDisplay("ADMIN"));
    assertEquals("Đã khóa", ProfileController.formatStatusDisplay("BANNED"));
  }

  @Test
  void auctionFiltersAndCardHelpersWorkAccurately() {
    Map<String, Object> auction = Map.of(
        "auctionId", "auc-100",
        "itemName", "iPhone 15 Pro Max",
        "category", "ELECTRONICS",
        "status", "RUNNING");

    assertTrue(AuctionListController.matchesStatusFilter(auction, "ALL"));
    assertTrue(AuctionListController.matchesStatusFilter(auction, "RUNNING"));
    assertFalse(AuctionListController.matchesStatusFilter(auction, "FINISHED"));

    assertTrue(AuctionListController.matchesCategoryFilter(auction, Set.of("ELECTRONICS")));
    assertFalse(AuctionListController.matchesCategoryFilter(auction, Set.of("ART")));
    assertTrue(AuctionListController.matchesSearchQuery(auction, "iphone"));
    assertTrue(AuctionListController.matchesSearchQuery(auction, "auc-100"));
    assertFalse(AuctionListController.matchesSearchQuery(auction, "macbook"));

    assertEquals("Điện tử", AuctionCardFactory.formatCategoryDisplay("ELECTRONICS"));
    assertEquals("badge-running", AuctionCardFactory.resolveStatusBadgeClass("RUNNING"));
  }

  @Test
  void biddingValidationCountdownPenaltyAndHistoryFormattingWork() {
    assertTrue(BiddingController.isSellerSelfBidding("u1", "alice", "u1", "alice"));
    assertNotNull(BiddingController.validateManualBid(
        new BigDecimal("2000000"), new BigDecimal("1000000"), new BigDecimal("100000"), true));
    assertNotNull(BiddingController.validateManualBid(
        new BigDecimal("1050000"), new BigDecimal("1000000"), new BigDecimal("100000"), false));
    assertNull(BiddingController.validateManualBid(
        new BigDecimal("1100000"), new BigDecimal("1000000"), new BigDecimal("100000"), false));

    assertNull(BiddingController.validateAutoBid(
        new BigDecimal("2000000"), new BigDecimal("100000"),
        new BigDecimal("1000000"), new BigDecimal("100000"), false));

    assertEquals("05:00", BiddingController.formatRemainingSeconds(300));
    assertEquals("01:01:05", BiddingController.formatRemainingSeconds(3665));
    assertEquals(new BigDecimal("40000"), BiddingController.calculateForfeitPenalty(new BigDecimal("100000")));
    assertEquals(
        "22:05:58 | user2 | 205,000 VNĐ",
        BiddingController.formatBidHistoryEntry("22:05:58", "user2", new BigDecimal("205000")));
    assertEquals("#1\n16:32:00", BiddingController.buildUniqueChartLabel("16:32:00", 1));
    assertEquals("#2\n16:32:00", BiddingController.buildUniqueChartLabel("16:32:00", 2));
  }

  @Test
  void sellerAndAdminHelpersValidateAndSearchCorrectly() {
    assertNull(SellerDashboardController.validateNewItem(
        "Laptop", "ELECTRONICS", "NEW", new BigDecimal("1000000")));
    assertNotNull(SellerDashboardController.validateNewItem(
        "", "ELECTRONICS", "NEW", new BigDecimal("1000000")));

    assertNull(SellerDashboardController.validateNewAuction("item-1", "30", new BigDecimal("500000")));
    assertNotNull(SellerDashboardController.validateNewAuction("item-1", "0", new BigDecimal("500000")));

    Map<String, Object> user = Map.of("username", "alice", "email", "alice@auction.local");
    assertTrue(AdminPanelController.matchesUserSearch(user, "alice"));
    assertTrue(AdminPanelController.matchesUserSearch(user, "auction.local"));
    assertFalse(AdminPanelController.matchesUserSearch(user, "bob"));
  }

  @Test
  void clientModelManagesSessionRoleAndAuctionCache() {
    ClientModel model = ClientModel.getInstance();
    model.setUsername("admin");
    model.setRole("ADMIN");
    model.setBalance(new BigDecimal("5000000"));
    model.setCachedAuctions(List.of(Map.of("id", "a1")));

    assertTrue(model.isAdmin());
    assertEquals(1, model.getCachedAuctions().size());

    model.clearSession();
    assertFalse(model.isAdmin());
    assertNull(model.getUsername());
    assertEquals(0, model.getCachedAuctions().size());
  }

  @Test
  void clientModelHandlesForceLogoutPushAndLocalItemImage() {
    ClientModel model = ClientModel.getInstance();
    model.setUsername("bob");
    model.setRole("NORMAL");

    Response forceLogout = Response.push(ActionType.FORCE_LOGOUT.name(), "Tài khoản đã bị khóa", null);
    model.onIncomingResponse(forceLogout);

    assertNull(model.getUsername());
    assertEquals("Tài khoản đã bị khóa", model.consumePendingLoginNotice());
    assertNull(model.consumePendingLoginNotice());

    model.putLocalItemImage("item-99", "file:///tmp/custom.png");
    assertEquals(
        "file:///tmp/custom.png",
        AuctionCardFactory.resolveProductImageUrl("", "item-99", "Custom", "OTHER"));
  }

  @Test
  void sellerDynamicAttributesSchedulingAndImageCodecWork() throws IOException {
    Map<String, Object> elec = SellerDashboardController.buildElectronicsAttributes("Apple", "iPhone 15", "12");
    assertEquals("Apple", elec.get("brand"));
    assertEquals("iPhone 15", elec.get("model"));
    assertEquals(12, elec.get("warrantyMonths"));

    Map<String, Object> art = SellerDashboardController.buildArtAttributes("Bùi Xuân Phái", "1985", "Sơn dầu");
    assertEquals("Bùi Xuân Phái", art.get("artist"));
    assertEquals(1985, art.get("yearCreated"));
    assertEquals("Sơn dầu", art.get("medium"));

    Map<String, Object> veh = SellerDashboardController.buildVehicleAttributes("Toyota", "Camry", "2022", "15,000");
    assertEquals("Toyota", veh.get("make"));
    assertEquals("Camry", veh.get("model"));
    assertEquals(2022, veh.get("year"));
    assertEquals(15000, veh.get("mileageKm"));

    LocalDateTime now = LocalDateTime.of(2026, 12, 13, 12, 0);
    LocalDateTime scheduled = SellerDashboardController.parseScheduledStartTime(
        LocalDate.of(2026, 12, 13), "14:30", now);
    assertEquals(LocalDateTime.of(2026, 12, 13, 14, 30), scheduled);
    assertThrows(IllegalArgumentException.class, () ->
        SellerDashboardController.parseScheduledStartTime(LocalDate.of(2026, 12, 13), "11:00", now));

    BufferedImage sample = new BufferedImage(80, 60, BufferedImage.TYPE_INT_RGB);
    String dataUri = ProductImageCodec.encodeBufferedImageToDataUri(sample);
    assertNotNull(dataUri);
    assertTrue(dataUri.startsWith("data:image/jpeg;base64,"));

    String embedded = ProductImageCodec.embedImageInDescription("Máy mới 99%", dataUri);
    assertEquals("Máy mới 99%", ProductImageCodec.stripImageMarker(embedded));
    assertEquals(dataUri, ProductImageCodec.extractImageDataUri(embedded));
    assertEquals(
        dataUri,
        AuctionCardFactory.resolveProductImageUrl("", "id-new", "SP Mới", "OTHER", embedded));
    String attrSummary = BiddingController.formatItemAttributesSummary(
        Map.of("brand", "Apple", "model", "iPhone 15", "warrantyMonths", 12));
    assertTrue(attrSummary.contains("Thương hiệu: Apple"));
    assertTrue(attrSummary.contains("Mẫu mã: iPhone 15"));
    assertTrue(attrSummary.contains("Bảo hành (tháng): 12"));

    ThemeManager.setDarkMode(false);
    assertFalse(ThemeManager.isDarkMode());
    assertEquals(ThemeManager.LABEL_SWITCH_TO_DARK, ThemeManager.getToggleButtonLabel());
    assertTrue(ThemeManager.toggle(null, null));
    assertTrue(ThemeManager.isDarkMode());
    assertEquals(ThemeManager.LABEL_SWITCH_TO_LIGHT, ThemeManager.getToggleButtonLabel());
    ThemeManager.setDarkMode(false);
  }
}
