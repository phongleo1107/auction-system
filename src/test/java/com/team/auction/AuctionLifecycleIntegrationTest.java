package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.config.AppConfig;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử tích hợp vòng đời phiên đấu giá giữa Model, Observer, DataSeeder và ví tiền User.
 * Lý do: Xác nhận tạm giữ/hoàn trả số dư, cộng doanh thu Seller, Anti-Sniping và thông báo Observer ăn khớp.
 * Triển khai: Cài đặt AuctionObserver ghi nhận sự kiện thật và chạy qua BidManager, AuctionManager.
 */
class AuctionLifecycleIntegrationTest {

  /** Đặt lại toàn bộ các Singleton service về trạng thái sạch trước mỗi test. */
  @BeforeEach
  void resetManagers() {
    UserManager.getInstance().reset();
    ItemManager.getInstance().reset();
    AuctionManager.getInstance().reset();
    BidManager.getInstance().reset();
  }

  /** Kiểm tra trọn luồng: seed dữ liệu -> bob đặt giá -> dave vượt giá (hoàn tiền bob) -> đóng phiên cộng doanh thu alice. */
  @Test
  @DisplayName("Luồng tích hợp: đặt giá, hoàn tiền khi bị vượt giá, cộng doanh thu và bắn Observer")
  void testFullBiddingSettlementAndObserverFlow() {
    DataSeeder.run();
    UserManager userManager = UserManager.getInstance();
    AuctionManager auctionManager = AuctionManager.getInstance();
    BidManager bidManager = BidManager.getInstance();

    User alice = findUserByUsername("alice");
    User bob = findUserByUsername("bob");
    User dave = userManager.register("dave", "dave123", "dave@auction.local", "Dave", Role.NORMAL);
    userManager.topUp(dave.getId(), new BigDecimal("100000000"));

    RecordingObserver observer = new RecordingObserver();
    auctionManager.addObserver(observer);

    Auction paintingAuction = auctionManager.listAuctions(AuctionStatus.RUNNING, ItemCategory.ART, null)
        .stream()
        .findFirst()
        .orElseThrow();

    BigDecimal bobInitial = bob.getBalance();
    BigDecimal daveInitial = dave.getBalance();
    BigDecimal bid1 = new BigDecimal("3000000");
    BigDecimal bid2 = new BigDecimal("3500000");

    bidManager.placeBid(paintingAuction.getId(), bob.getId(), bid1);
    assertEquals(0, bobInitial.subtract(bid1).compareTo(bob.getBalance()));
    assertEquals(1, observer.bidEvents.size());

    bidManager.placeBid(paintingAuction.getId(), dave.getId(), bid2);
    assertEquals(0, bobInitial.compareTo(bob.getBalance()));
    assertEquals(0, daveInitial.subtract(bid2).compareTo(dave.getBalance()));
    assertEquals(2, observer.bidEvents.size());
    assertEquals(dave.getId(), paintingAuction.getCurrentWinnerId());

    auctionManager.closeAuction(paintingAuction.getId(), alice.getId(), false);
    assertEquals(AuctionStatus.FINISHED, paintingAuction.getStatus());
    assertEquals(0, BigDecimal.ZERO.compareTo(alice.getRevenue()));
    assertEquals(1, observer.closedEvents.size());
    assertEquals(paintingAuction.getId(), observer.closedEvents.get(0).getId());

    auctionManager.payAuction(paintingAuction.getId(), dave.getId());
    assertEquals(AuctionStatus.PAID, paintingAuction.getStatus());
    assertEquals(0, bid2.compareTo(alice.getRevenue()));
    assertEquals(2, observer.closedEvents.size());
  }

  /** Kiểm tra đặt giá trong cửa sổ Anti-Sniping tự gia hạn endTime và bắn onAuctionExtended. */
  @Test
  @DisplayName("Đặt giá phút chót trong cửa sổ Anti-Sniping tự gia hạn phiên và bắn onAuctionExtended")
  void testAntiSnipingExtendsAuctionAndNotifiesObserver() {
    UserManager userManager = UserManager.getInstance();
    ItemManager itemManager = ItemManager.getInstance();
    AuctionManager auctionManager = AuctionManager.getInstance();
    BidManager bidManager = BidManager.getInstance();

    User seller = userManager.register("seller1", "123456", "s1@auction.local", "Seller", Role.NORMAL);
    User bidder = userManager.register("bidder1", "123456", "b1@auction.local", "Bidder", Role.NORMAL);
    userManager.topUp(bidder.getId(), new BigDecimal("5000000"));

    Item item = itemManager.createItem(
        ItemCategory.OTHER, "Đồng hồ", "Mô tả", seller.getId(),
        new BigDecimal("1000000"), ItemCondition.NEW, Map.of());

    LocalDateTime now = LocalDateTime.now();
    LocalDateTime initialEnd = now.plusSeconds(15);
    Auction auction = auctionManager.createAuction(
        item.getId(), seller.getId(), new BigDecimal("100000"),
        now.minusMinutes(1), initialEnd);

    RecordingObserver observer = new RecordingObserver();
    auctionManager.addObserver(observer);

    bidManager.placeBid(auction.getId(), bidder.getId(), new BigDecimal("1000000"));

    assertEquals(
        initialEnd.plusSeconds(AppConfig.SNIPING_EXTENSION_SECONDS),
        auction.getEndTime());
    assertEquals(1, observer.extendEvents.size());
    assertTrue(observer.bidEvents.size() >= 1);
  }

  /** Tìm người dùng theo username từ UserManager. */
  private static User findUserByUsername(String username) {
    return UserManager.getInstance().findAll().stream()
        .filter(u -> username.equals(u.getUsername()))
        .findFirst()
        .orElseThrow();
  }

  /** Observer ghi nhận các sự kiện đấu giá phục vụ kiểm thử tích hợp. */
  private static final class RecordingObserver implements AuctionObserver {

    private final List<BidTransaction> bidEvents = new CopyOnWriteArrayList<>();
    private final List<LocalDateTime> extendEvents = new CopyOnWriteArrayList<>();
    private final List<Auction> closedEvents = new CopyOnWriteArrayList<>();

    @Override
    public void onBidPlaced(Auction auction, BidTransaction bid) {
      bidEvents.add(bid);
    }

    @Override
    public void onAuctionExtended(Auction auction, LocalDateTime newEndTime) {
      extendEvents.add(newEndTime);
    }

    @Override
    public void onAuctionClosed(Auction auction) {
      closedEvents.add(auction);
    }
  }
}
