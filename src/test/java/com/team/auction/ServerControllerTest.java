package com.team.auction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.team.auction.controller.AdminController;
import com.team.auction.controller.AuctionController;
import com.team.auction.controller.BidController;
import com.team.auction.controller.UserController;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.protocol.ResponseStatus;
import com.team.auction.server.Session;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;

/**
 * Mục tiêu: Kiểm thử 4 lớp adapter controller phía Server (User, Auction, Bid, Admin).
 * Lý do: Đảm bảo chuyển đổi JSON Request/Response chính xác, không rò rỉ mật khẩu và giữ đúng bảo mật Session.
 * Triển khai: Dùng Mockito mock các Manager và kiểm chứng đầu vào/đầu ra cho từng ActionType.
 */
class ServerControllerTest {

  /** Kiểm thử đầy đủ các action của UserController: login, register, profile, password, topUp, logout. */
  @Test
  @SuppressWarnings("unchecked")
  void userControllerHandlesAuthProfileAndTopUp() {
    UserManager userManager = mock(UserManager.class);
    UserController controller = new UserController(userManager);
    Session session = new Session();

    User alice = new User("alice", "secretHash", "secretSalt",
        "alice@example.com", "Alice Nguyen", Role.NORMAL);
    alice.setBalance(new BigDecimal("1000"));
    String aliceId = alice.getId();

    when(userManager.login("alice", "123456")).thenReturn(alice);
    Response loginRes = controller.login(
        new Request(ActionType.LOGIN.name(), Map.of("username", "alice", "password", "123456"), "r1"),
        session);
    assertTrue(loginRes.isSuccess());
    assertEquals("r1", loginRes.getRequestId());
    assertTrue(session.isAuthenticated());
    assertEquals(aliceId, session.getUserId());
    Map<String, Object> loginData = (Map<String, Object>) loginRes.getData();
    assertEquals("alice", loginData.get("username"));
    assertFalse(loginData.containsKey("passwordHash"));
    assertFalse(loginData.containsKey("passwordSalt"));

    when(userManager.register("bob", "123456", "bob@example.com", "Bob", Role.NORMAL)).thenReturn(alice);
    Response regRes = controller.register(new Request(ActionType.REGISTER.name(), Map.of(
        "username", "bob", "password", "123456", "email", "bob@example.com",
        "fullName", "Bob", "balance", 150000.0, "role", "ADMIN"), "r2"));
    assertTrue(regRes.isSuccess());
    verify(userManager).register("bob", "123456", "bob@example.com", "Bob", Role.NORMAL);
    verify(userManager).topUp(aliceId, BigDecimal.valueOf(150000.0));

    Response excessiveRegistration = controller.register(new Request(ActionType.REGISTER.name(), Map.of(
        "username", "eve", "password", "123456", "email", "eve@example.com",
        "balance", 99999), "r2-limit"));
    assertEquals(ResponseStatus.ERROR, excessiveRegistration.getStatus());

    when(userManager.findById(aliceId)).thenReturn(Optional.of(alice));
    Response profileRes = controller.getProfile(
        new Request(ActionType.GET_PROFILE.name(), Map.of(), "r3"), session);
    assertTrue(profileRes.isSuccess());

    Response pwdRes = controller.updatePassword(
        new Request(ActionType.UPDATE_PASSWORD.name(),
            Map.of("oldPassword", "123456", "newPassword", "654321"), "r4"), session);
    assertTrue(pwdRes.isSuccess());
    verify(userManager).changePassword(aliceId, "123456", "654321");

    Response topUpRes = controller.topUp(
        new Request(ActionType.TOP_UP.name(), Map.of("amount", "250"), "r5"), session);
    assertTrue(topUpRes.isSuccess());
    verify(userManager).topUp(aliceId, new BigDecimal("250"));
    Response largeTopUp = controller.topUp(new Request(ActionType.TOP_UP.name(),
        Map.of("amount", "100001"), "r5-large"), session);
    assertTrue(largeTopUp.isSuccess());
    verify(userManager).topUp(aliceId, new BigDecimal("100001"));

    Response logoutRes = controller.logout(
        new Request(ActionType.LOGOUT.name(), Map.of(), "r6"), session);
    assertTrue(logoutRes.isSuccess());
    assertFalse(session.isAuthenticated());

    Response unauthRes = controller.getProfile(
        new Request(ActionType.GET_PROFILE.name(), Map.of(), "r7"), session);
    assertEquals(ResponseStatus.ERROR, unauthRes.getStatus());
  }

  /** Kiểm thử các action của AuctionController cho Item và Auction. */
  @Test
  @SuppressWarnings("unchecked")
  void auctionControllerHandlesItemsAndAuctions() {
    ItemManager itemManager = mock(ItemManager.class);
    AuctionManager auctionManager = mock(AuctionManager.class);
    UserManager userManager = mock(UserManager.class);
    AuctionController controller = new AuctionController(itemManager, auctionManager, userManager);

    User seller = new User("seller1", "h", "s", "s@x.com", "Seller", Role.NORMAL);
    String sellerId = seller.getId();
    Session session = new Session();
    session.login(sellerId, "seller1", Role.NORMAL);

    Item item = new Electronics("Laptop", "Pro", sellerId,
        new BigDecimal("1000"), ItemCondition.NEW, "Apple", "MacBook Pro", 12);
    String itemId = item.getId();
    Auction auction = new Auction(itemId, sellerId, new BigDecimal("1000"), new BigDecimal("50"),
        LocalDateTime.now().minusMinutes(5), LocalDateTime.now().plusMinutes(30));
    auction.setStatus(AuctionStatus.RUNNING);
    String auctionId = auction.getId();

    when(itemManager.createItem(eq(ItemCategory.ELECTRONICS), eq("Laptop"), eq("Pro"), eq(sellerId),
        eq(new BigDecimal("1000")), eq(ItemCondition.NEW), any())).thenReturn(item);
    when(itemManager.findBySellerId(sellerId)).thenReturn(List.of(item));
    when(itemManager.findById(itemId)).thenReturn(Optional.of(item));
    when(itemManager.getImageUrl(itemId)).thenReturn("https://cdn.example.com/macbook.png");
    when(userManager.findById(sellerId)).thenReturn(Optional.of(seller));
    when(auctionManager.listAuctions(AuctionStatus.RUNNING, ItemCategory.ELECTRONICS, "Lap"))
        .thenReturn(List.of(auction));
    when(auctionManager.findById(auctionId)).thenReturn(Optional.of(auction));
    when(auctionManager.createAuction(eq(itemId), eq(sellerId), eq(new BigDecimal("50")), any(), any()))
        .thenReturn(auction);
    when(auctionManager.getSellerAuctions(sellerId)).thenReturn(List.of(auction));

    Response createItemRes = controller.createItem(new Request(ActionType.CREATE_ITEM.name(),
        Map.of("category", "ELECTRONICS", "name", "Laptop", "description", "Pro",
            "startingPrice", 1000, "condition", "NEW", "brand", "RootBrand", "model", "RootModel",
            "imageUrl", "https://cdn.example.com/macbook.png",
            "attributes", Map.of("brand", "NestedBrand")), "c1"), session);
    assertTrue(createItemRes.isSuccess());
    verify(itemManager).setImageUrl(itemId, "https://cdn.example.com/macbook.png");
    Map<String, Object> createdItemData = (Map<String, Object>) createItemRes.getData();
    assertEquals("https://cdn.example.com/macbook.png", createdItemData.get("imageUrl"));
    Map<String, Object> createdAttrs = (Map<String, Object>) createdItemData.get("attributes");
    assertEquals("Apple", createdAttrs.get("brand"));
    assertEquals("MacBook Pro", createdAttrs.get("model"));
    assertEquals(12, createdAttrs.get("warrantyMonths"));
    org.mockito.ArgumentCaptor<Map<String, Object>> attributesCaptor =
        org.mockito.ArgumentCaptor.forClass(Map.class);
    verify(itemManager).createItem(eq(ItemCategory.ELECTRONICS), eq("Laptop"), eq("Pro"), eq(sellerId),
        eq(new BigDecimal("1000")), eq(ItemCondition.NEW), attributesCaptor.capture());
    assertEquals("NestedBrand", attributesCaptor.getValue().get("brand"));
    assertEquals("RootModel", attributesCaptor.getValue().get("model"));

    Response myItemsRes = controller.myItems(
        new Request(ActionType.MY_ITEMS.name(), Map.of(), "c2"), session);
    assertTrue(myItemsRes.isSuccess());
    assertEquals(1, ((List<?>) myItemsRes.getData()).size());

    Response listRes = controller.listAuctions(new Request(ActionType.LIST_AUCTIONS.name(),
        Map.of("status", "running", "category", "electronics", "keyword", "Lap"), "c3"));
    assertTrue(listRes.isSuccess());
    List<Map<String, Object>> listed = (List<Map<String, Object>>) listRes.getData();
    assertEquals("Laptop", listed.get(0).get("itemName"));
    assertEquals("seller1", listed.get(0).get("sellerName"));
    assertEquals("https://cdn.example.com/macbook.png", listed.get(0).get("imageUrl"));
    Map<String, Object> listedAttrs = (Map<String, Object>) listed.get(0).get("attributes");
    assertEquals("Apple", listedAttrs.get("brand"));
    assertEquals(12, listedAttrs.get("warrantyMonths"));

    Response getRes = controller.getAuction(
        new Request(ActionType.GET_AUCTION.name(), Map.of("auctionId", auctionId), "c4"));
    assertTrue(getRes.isSuccess());

    Response createAucRes = controller.createAuction(new Request(ActionType.CREATE_AUCTION.name(),
        Map.of("itemId", itemId, "minBidStep", "50", "durationMinutes", 30), "c5"), session);
    assertTrue(createAucRes.isSuccess());

    Response myAucRes = controller.myAuctions(
        new Request(ActionType.MY_AUCTIONS.name(), Map.of(), "c6"), session);
    assertTrue(myAucRes.isSuccess());

    Response closeRes = controller.closeMyAuction(
        new Request(ActionType.CLOSE_MY_AUCTION.name(), Map.of("auctionId", auctionId), "c7"), session);
    assertTrue(closeRes.isSuccess());
    verify(auctionManager).closeAuction(auctionId, sellerId, false);

    when(auctionManager.payAuction(auctionId, sellerId)).thenReturn(auction);
    Response payRes = controller.payAuction(
        new Request(AuctionController.ACTION_PAY_AUCTION, Map.of("auctionId", auctionId), "c8"), session);
    assertTrue(payRes.isSuccess());
    verify(auctionManager).payAuction(auctionId, sellerId);

    when(auctionManager.forfeitAuction(auctionId, sellerId)).thenReturn(new BigDecimal("400"));
    Response forfeitRes = controller.forfeitAuction(
        new Request(AuctionController.ACTION_FORFEIT_AUCTION, Map.of("auctionId", auctionId), "c9"), session);
    assertTrue(forfeitRes.isSuccess());
    assertEquals(new BigDecimal("400"), ((Map<String, Object>) forfeitRes.getData()).get("penalty"));
    verify(auctionManager).forfeitAuction(auctionId, sellerId);
  }

  /** Kiểm tra người dùng bị khóa không thể tạo sản phẩm hoặc đóng phiên của mình. */
  @Test
  void auctionControllerRejectsBannedSellerActions() {
    ItemManager itemManager = mock(ItemManager.class);
    AuctionManager auctionManager = mock(AuctionManager.class);
    UserManager userManager = mock(UserManager.class);
    AuctionController controller = new AuctionController(itemManager, auctionManager, userManager);
    User banned = new User("banned", "h", "s", "banned@example.com", "Banned", Role.NORMAL);
    banned.setStatus(UserStatus.BANNED);
    Session session = new Session();
    session.login(banned.getId(), banned.getUsername(), banned.getRole());
    when(userManager.findById(banned.getId())).thenReturn(Optional.of(banned));

    Response createItem = controller.createItem(new Request(ActionType.CREATE_ITEM.name(),
        Map.of("name", "Item", "startingPrice", 100), "banned-item"), session);
    Response closeAuction = controller.closeMyAuction(new Request(ActionType.CLOSE_MY_AUCTION.name(),
        Map.of("auctionId", "auction-1"), "banned-close"), session);

    assertEquals(ResponseStatus.ERROR, createItem.getStatus());
    assertEquals(ResponseStatus.ERROR, closeAuction.getStatus());
    verify(itemManager, never()).createItem(any(), any(), any(), any(), any(), any(), any());
    verify(auctionManager, never()).closeAuction(any(), any(), any(boolean.class));
  }

  /** Kiểm thử các action của BidController cho đặt giá, Auto-Bid và lịch sử bid. */
  @Test
  @SuppressWarnings("unchecked")
  void bidControllerHandlesManualAutoBidAndHistory() {
    BidManager bidManager = mock(BidManager.class);
    AuctionManager auctionManager = mock(AuctionManager.class);
    UserManager userManager = mock(UserManager.class);
    BidController controller = new BidController(bidManager, auctionManager, userManager);

    User bob = new User("bob", "h", "s", "bob@x.com", "Bob", Role.NORMAL);
    String bobId = bob.getId();
    Session session = new Session();
    session.login(bobId, "bob", Role.NORMAL);

    Auction auction = new Auction("i1", "s1", new BigDecimal("1000"), new BigDecimal("50"),
        LocalDateTime.now().minusMinutes(1), LocalDateTime.now().plusMinutes(10));
    auction.setStatus(AuctionStatus.RUNNING);
    String auctionId = auction.getId();
    BidTransaction tx = new BidTransaction(auctionId, bobId, new BigDecimal("1100"));
    AutoBid autoBid = new AutoBid(auctionId, bobId, new BigDecimal("1500"));

    when(userManager.findById(bobId)).thenReturn(Optional.of(bob));
    when(auctionManager.findById(auctionId)).thenReturn(Optional.of(auction));
    when(bidManager.placeBid(auctionId, bobId, new BigDecimal("1100"))).thenReturn(tx);
    when(bidManager.setAutoBid(auctionId, bobId, new BigDecimal("1500"))).thenReturn(autoBid);
    doNothing().when(bidManager).cancelAutoBid(auctionId, bobId);
    when(bidManager.getBidHistory(auctionId)).thenReturn(List.of(tx));

    Response bidRes = controller.placeBid(new Request(ActionType.PLACE_BID.name(),
        Map.of("auctionId", auctionId, "amount", "1100"), "b1"), session);
    assertTrue(bidRes.isSuccess());
    Map<String, Object> bidData = (Map<String, Object>) bidRes.getData();
    assertEquals("bob", bidData.get("bidderName"));
    assertEquals(new BigDecimal("1000"), bidData.get("currentPrice"));

    Response autoRes = controller.setAutoBid(new Request(ActionType.SET_AUTO_BID.name(),
        Map.of("auctionId", auctionId, "maxAmount", "1500"), "b2"), session);
    assertTrue(autoRes.isSuccess());

    Response cancelRes = controller.cancelAutoBid(new Request(ActionType.CANCEL_AUTO_BID.name(),
        Map.of("auctionId", auctionId), "b3"), session);
    assertTrue(cancelRes.isSuccess());
    verify(bidManager).cancelAutoBid(auctionId, bobId);

    Response historyRes = controller.bidHistory(new Request(ActionType.BID_HISTORY.name(),
        Map.of("auctionId", auctionId), "b4"));
    assertTrue(historyRes.isSuccess());
    assertEquals(1, ((List<?>) historyRes.getData()).size());
  }

  /** Kiểm thử các action quản trị của AdminController: listUsers, banUser, unbanUser, closeAuction. */
  @Test
  @SuppressWarnings("unchecked")
  void adminControllerHandlesUsersAndForceClose() {
    UserManager userManager = mock(UserManager.class);
    AuctionManager auctionManager = mock(AuctionManager.class);
    ItemManager itemManager = mock(ItemManager.class);
    AdminController controller = new AdminController(userManager, auctionManager, itemManager);

    User alice = new User("alice", "h", "s", "alice@x.com", "Alice", Role.NORMAL);
    User bob = new User("bob", "h", "s", "bob@x.com", "Bob", Role.NORMAL);
    bob.setStatus(UserStatus.BANNED);
    String bobId = bob.getId();

    when(userManager.findAll()).thenReturn(List.of(alice, bob));
    when(userManager.findById(bobId)).thenReturn(Optional.of(bob));
    when(auctionManager.findById("a1")).thenReturn(Optional.empty());

    Response listRes = controller.listUsers(new Request(ActionType.LIST_USERS.name(),
        Map.of("keyword", "ali"), "ad1"));
    assertTrue(listRes.isSuccess());
    List<Map<String, Object>> users = (List<Map<String, Object>>) listRes.getData();
    assertEquals(1, users.size());
    assertEquals("alice", users.get(0).get("username"));
    assertNull(users.get(0).get("passwordHash"));

    Response banRes = controller.banUser(new Request(ActionType.BAN_USER.name(),
        Map.of("userId", bobId), "ad2"));
    assertTrue(banRes.isSuccess());
    verify(userManager).setBanned(bobId, true);

    Response unbanRes = controller.unbanUser(new Request(ActionType.UNBAN_USER.name(),
        Map.of("userId", bobId), "ad3"));
    assertTrue(unbanRes.isSuccess());
    verify(userManager).setBanned(bobId, false);

    Response closeRes = controller.closeAuction(new Request(ActionType.ADMIN_CLOSE_AUCTION.name(),
        Map.of("auctionId", "a1"), "ad4"));
    assertTrue(closeRes.isSuccess());
    verify(auctionManager).closeAuction("a1", "ADMIN", true);
  }
}
