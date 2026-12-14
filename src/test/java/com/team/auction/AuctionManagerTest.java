package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.exception.AuctionExisted;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.model.exception.IllegalAuctionStateException;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.persistence.dao.AuctionDao;
import com.team.auction.persistence.dao.InMemoryAuctionDao;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho AuctionManager với JUnit 5 và Mockito.
 * Lý do: Xác nhận tạo phiên, lọc tìm kiếm, phân quyền đóng phiên, vòng đời tự động và thông báo Observer.
 * Triển khai: Reset các Singleton Manager trước/sau mỗi test và dùng Mockito xác minh AuctionObserver, AuctionDao.
 */
class AuctionManagerTest {

  private UserManager userManager;
  private ItemManager itemManager;
  private AuctionManager auctionManager;
  private BidManager bidManager;
  private AuctionObserver observer;

  /** Thiết lập các Singleton Manager sạch và đăng ký Observer mock trước mỗi bài test. */
  @BeforeEach
  void setUp() {
    userManager = UserManager.getInstance();
    itemManager = ItemManager.getInstance();
    auctionManager = AuctionManager.getInstance();
    bidManager = BidManager.getInstance();

    bidManager.reset();
    auctionManager.reset();
    itemManager.reset();
    userManager.reset();

    observer = mock(AuctionObserver.class);
    auctionManager.addObserver(observer);
  }

  /** Dọn dẹp trạng thái các Singleton Manager sau mỗi bài test. */
  @AfterEach
  void tearDown() {
    bidManager.reset();
    auctionManager.reset();
    itemManager.reset();
    userManager.reset();
  }

  /** Kiểm tra validate đầu vào, kiểm tra quyền sở hữu sản phẩm, chống trùng phiên và gán trạng thái ban đầu. */
  @Test
  @DisplayName("createAuction: validate đầu vào, kiểm tra chủ sở hữu, chống trùng và đặt trạng thái theo mốc thời gian")
  void testCreateAuctionValidationAndInitialStatus() {
    User seller = userManager.register("seller", "pass123", "seller@test.com", "Seller", Role.NORMAL);
    User other = userManager.register("other", "pass123", "other@test.com", "Other", Role.NORMAL);
    Item itemPending = itemManager.createItem(
        ItemCategory.ART, "Tranh sơn dầu", "Bản gốc", seller.getId(),
        new BigDecimal("1000"), ItemCondition.NEW, Map.of());
    Item itemRunning = itemManager.createItem(
        ItemCategory.ELECTRONICS, "Laptop", "Mỏng nhẹ", seller.getId(),
        new BigDecimal("2000"), ItemCondition.LIKE_NEW, Map.of());
    Item itemPast = itemManager.createItem(
        ItemCategory.OTHER, "Đồng hồ cổ", "Sưu tầm", seller.getId(),
        new BigDecimal("500"), ItemCondition.USED, Map.of());

    LocalDateTime now = LocalDateTime.now();

    assertThrows(AuctionException.class, () -> auctionManager.createAuction(
        " ", seller.getId(), BigDecimal.TEN, now, now.plusMinutes(5)));
    assertThrows(AuctionException.class, () -> auctionManager.createAuction(
        itemPending.getId(), " ", BigDecimal.TEN, now, now.plusMinutes(5)));
    assertThrows(AuctionException.class, () -> auctionManager.createAuction(
        itemPending.getId(), seller.getId(), BigDecimal.ZERO, now, now.plusMinutes(5)));
    assertThrows(AuctionException.class, () -> auctionManager.createAuction(
        itemPending.getId(), seller.getId(), BigDecimal.TEN, now.plusMinutes(5), now));
    assertThrows(AuctionException.class, () -> auctionManager.createAuction(
        "missing-item", seller.getId(), BigDecimal.TEN, now, now.plusMinutes(5)));
    assertThrows(AuthenticationException.class, () -> auctionManager.createAuction(
        itemPending.getId(), other.getId(), BigDecimal.TEN, now, now.plusMinutes(5)));

    Auction pending = auctionManager.createAuction(
        itemPending.getId(), seller.getId(), new BigDecimal("50"),
        now.plusMinutes(5), now.plusMinutes(15));
    assertEquals(AuctionStatus.PENDING, pending.getStatus());

    assertThrows(AuctionExisted.class, () -> auctionManager.createAuction(
        itemPending.getId(), seller.getId(), new BigDecimal("50"),
        now.plusMinutes(1), now.plusMinutes(10)));

    Auction running = auctionManager.createAuction(
        itemRunning.getId(), seller.getId(), new BigDecimal("100"),
        now.minusMinutes(1), now.plusMinutes(10));
    assertEquals(AuctionStatus.RUNNING, running.getStatus());

    Auction canceled = auctionManager.createAuction(
        itemPast.getId(), seller.getId(), new BigDecimal("20"),
        now.minusMinutes(10), now.minusMinutes(1));
    assertEquals(AuctionStatus.CANCELED, canceled.getStatus());
    assertEquals(3, auctionManager.count());

    seller.setStatus(com.team.auction.model.enums.UserStatus.BANNED);
    assertThrows(AuthenticationException.class, () -> auctionManager.createAuction(
        itemPast.getId(), seller.getId(), new BigDecimal("20"),
        now.plusMinutes(1), now.plusMinutes(10)));
  }

  /** Kiểm tra hai request đồng thời cho cùng sản phẩm chỉ tạo được một phiên active. */
  @Test
  @DisplayName("createAuction đồng thời: chỉ một request tạo phiên cho cùng sản phẩm")
  void testConcurrentCreateAuctionForSameItem() throws InterruptedException {
    User seller = userManager.register("raceSeller", "pass123", "race@test.com", "Seller", Role.NORMAL);
    Item item = itemManager.createItem(ItemCategory.OTHER, "Item", "", seller.getId(),
        new BigDecimal("100"), ItemCondition.NEW, Map.of());
    LocalDateTime startTime = LocalDateTime.now().plusMinutes(1);
    AtomicInteger created = new AtomicInteger();
    AtomicInteger existed = new AtomicInteger();
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(2);
    ExecutorService executor = Executors.newFixedThreadPool(2);

    for (int i = 0; i < 2; i++) {
      executor.submit(() -> {
        ready.countDown();
        try {
          start.await();
          auctionManager.createAuction(item.getId(), seller.getId(), BigDecimal.TEN,
              startTime, startTime.plusMinutes(10));
          created.incrementAndGet();
        } catch (AuctionExisted expected) {
          existed.incrementAndGet();
        } catch (InterruptedException interrupted) {
          Thread.currentThread().interrupt();
        } finally {
          done.countDown();
        }
      });
    }
    assertTrue(ready.await(5, TimeUnit.SECONDS));
    start.countDown();
    assertTrue(done.await(5, TimeUnit.SECONDS));
    executor.shutdownNow();

    assertEquals(1, created.get());
    assertEquals(1, existed.get());
    assertEquals(1, auctionManager.count());
  }

  /** Kiểm tra lọc phiên theo trạng thái, danh mục, từ khóa và lấy danh sách phiên theo Seller. */
  @Test
  @DisplayName("listAuctions & getSellerAuctions: lọc theo trạng thái, danh mục, từ khóa và người bán")
  void testListAuctionsAndSellerFilter() {
    User seller1 = userManager.register("seller1", "pass123", "s1@test.com", "S1", Role.NORMAL);
    User seller2 = userManager.register("seller2", "pass123", "s2@test.com", "S2", Role.NORMAL);

    Item laptop = itemManager.createItem(
        ItemCategory.ELECTRONICS, "MacBook Pro", "Chip M3 Pro", seller1.getId(),
        new BigDecimal("30000"), ItemCondition.NEW, Map.of());
    Item painting = itemManager.createItem(
        ItemCategory.ART, "Tranh Thu", "Phong cảnh mùa thu", seller2.getId(),
        new BigDecimal("5000"), ItemCondition.LIKE_NEW, Map.of());

    LocalDateTime now = LocalDateTime.now();
    Auction a1 = auctionManager.createAuction(
        laptop.getId(), seller1.getId(), new BigDecimal("500"),
        now.minusMinutes(2), now.plusMinutes(20));
    Auction a2 = auctionManager.createAuction(
        painting.getId(), seller2.getId(), new BigDecimal("200"),
        now.plusMinutes(5), now.plusMinutes(30));

    assertEquals(1, auctionManager.listAuctions(AuctionStatus.RUNNING, null, null).size());
    assertEquals(a1.getId(),
        auctionManager.listAuctions(null, ItemCategory.ELECTRONICS, null).get(0).getId());
    assertEquals(a2.getId(),
        auctionManager.listAuctions(null, null, "mùa thu").get(0).getId());
    assertEquals(a1.getId(),
        auctionManager.listAuctions(null, null, a1.getId().substring(0, 6)).get(0).getId());
    assertTrue(auctionManager.listAuctions(AuctionStatus.FINISHED, null, null).isEmpty());

    assertEquals(1, auctionManager.getSellerAuctions(seller1.getId()).size());
    assertEquals(a1.getId(), auctionManager.getSellerAuctions(seller1.getId()).get(0).getId());
    assertTrue(auctionManager.getSellerAuctions(" ").isEmpty());
    assertTrue(auctionManager.getSellerAuctions(null).isEmpty());
  }

  /** Kiểm tra đóng phiên thủ công: phân quyền, chuyển trạng thái FINISHED/CANCELED, cộng doanh thu và notify. */
  @Test
  @DisplayName("closeAuction: kiểm tra quyền Seller/Admin, cộng doanh thu khi có winner và gọi Observer")
  void testCloseAuctionPermissionsRevenueAndObserver() {
    User seller = userManager.register("seller", "pass123", "seller@test.com", "Seller", Role.NORMAL);
    User bidder = userManager.register("bidder", "pass123", "bidder@test.com", "Bidder", Role.NORMAL);
    User stranger = userManager.register("stranger", "pass123", "stranger@test.com", "Stranger", Role.NORMAL);
    userManager.topUp(bidder.getId(), new BigDecimal("5000"));

    Item itemWithBid = itemManager.createItem(
        ItemCategory.ELECTRONICS, "Tai nghe", "Chống ồn", seller.getId(),
        new BigDecimal("1000"), ItemCondition.NEW, Map.of());
    Item itemNoBid = itemManager.createItem(
        ItemCategory.ART, "Tượng gỗ", "Thủ công", seller.getId(),
        new BigDecimal("800"), ItemCondition.USED, Map.of());

    LocalDateTime now = LocalDateTime.now();
    Auction auctionWithBid = auctionManager.createAuction(
        itemWithBid.getId(), seller.getId(), new BigDecimal("100"),
        now.minusMinutes(1), now.plusMinutes(10));
    Auction auctionNoBid = auctionManager.createAuction(
        itemNoBid.getId(), seller.getId(), new BigDecimal("100"),
        now.minusMinutes(1), now.plusMinutes(10));

    bidManager.placeBid(auctionWithBid.getId(), bidder.getId(), new BigDecimal("1200"));

    assertThrows(AuctionException.class,
        () -> auctionManager.closeAuction("missing-id", seller.getId(), false));
    assertThrows(AuthenticationException.class,
        () -> auctionManager.closeAuction(auctionWithBid.getId(), stranger.getId(), false));

    // Seller đóng phiên chưa có bid -> CANCELED, doanh thu vẫn 0
    auctionManager.closeAuction(auctionNoBid.getId(), seller.getId(), false);
    assertEquals(AuctionStatus.CANCELED, auctionNoBid.getStatus());
    assertEquals(0, BigDecimal.ZERO.compareTo(seller.getRevenue()));

    // Admin đóng cưỡng bức phiên đã có bid -> FINISHED, chưa cộng doanh thu cho tới khi người thắng thanh toán
    auctionManager.closeAuction(auctionWithBid.getId(), "admin-id", true);
    assertEquals(AuctionStatus.FINISHED, auctionWithBid.getStatus());
    assertEquals(0, BigDecimal.ZERO.compareTo(seller.getRevenue()));

    // Không được đóng lại phiên đã kết thúc
    assertThrows(IllegalAuctionStateException.class,
        () -> auctionManager.closeAuction(auctionWithBid.getId(), seller.getId(), true));

    verify(observer, times(1)).onAuctionClosed(auctionNoBid);
    verify(observer, times(1)).onAuctionClosed(auctionWithBid);
  }

  /** Kiểm tra người thắng thanh toán (PAID -> cộng doanh thu) và bỏ nhận hàng (CANCELED + phạt 40% giá khởi điểm). */
  @Test
  @DisplayName("payAuction & forfeitAuction: xác nhận thanh toán cộng doanh thu, bỏ nhận hàng phạt 40% và hoàn phần dư")
  void testPayAuctionAndForfeitAuction() {
    User seller = userManager.register("sellerPay", "pass123", "sp@test.com", "Seller", Role.NORMAL);
    User winner = userManager.register("winnerPay", "pass123", "wp@test.com", "Winner", Role.NORMAL);
    User stranger = userManager.register("strangerPay", "pass123", "st@test.com", "Stranger", Role.NORMAL);
    userManager.topUp(winner.getId(), new BigDecimal("10000"));

    Item itemPay = itemManager.createItem(
        ItemCategory.ELECTRONICS, "Loa", "Bluetooth", seller.getId(),
        new BigDecimal("1000"), ItemCondition.NEW, Map.of());
    Item itemForfeit = itemManager.createItem(
        ItemCategory.ART, "Tranh", "Sơn dầu", seller.getId(),
        new BigDecimal("1000"), ItemCondition.NEW, Map.of());

    LocalDateTime now = LocalDateTime.now();
    Auction auctionPay = auctionManager.createAuction(
        itemPay.getId(), seller.getId(), new BigDecimal("100"),
        now.minusMinutes(1), now.plusMinutes(10));
    Auction auctionForfeit = auctionManager.createAuction(
        itemForfeit.getId(), seller.getId(), new BigDecimal("100"),
        now.minusMinutes(1), now.plusMinutes(10));

    // Đặt giá: tổng tạm giữ 1500 + 2000 = 3500 -> số dư còn 6500
    bidManager.placeBid(auctionPay.getId(), winner.getId(), new BigDecimal("1500"));
    bidManager.placeBid(auctionForfeit.getId(), winner.getId(), new BigDecimal("2000"));
    assertEquals(0, new BigDecimal("6500").compareTo(winner.getBalance()));

    // Chưa FINISHED thì không thể thanh toán hoặc bỏ nhận hàng
    assertThrows(IllegalAuctionStateException.class,
        () -> auctionManager.payAuction(auctionPay.getId(), winner.getId()));
    assertThrows(IllegalAuctionStateException.class,
        () -> auctionManager.forfeitAuction(auctionForfeit.getId(), winner.getId()));

    auctionManager.closeAuction(auctionPay.getId(), seller.getId(), false);
    auctionManager.closeAuction(auctionForfeit.getId(), seller.getId(), false);
    assertEquals(0, BigDecimal.ZERO.compareTo(seller.getRevenue()));

    // Người không thắng không được thanh toán hoặc bỏ nhận hàng
    assertThrows(AuthenticationException.class,
        () -> auctionManager.payAuction(auctionPay.getId(), stranger.getId()));
    assertThrows(AuthenticationException.class,
        () -> auctionManager.forfeitAuction(auctionForfeit.getId(), stranger.getId()));

    // Thanh toán thành công -> PAID, cộng doanh thu 1500 cho người bán
    auctionManager.payAuction(auctionPay.getId(), winner.getId());
    assertEquals(AuctionStatus.PAID, auctionPay.getStatus());
    assertEquals(0, new BigDecimal("1500").compareTo(seller.getRevenue()));
    assertThrows(IllegalAuctionStateException.class,
        () -> auctionManager.payAuction(auctionPay.getId(), winner.getId()));

    // Bỏ nhận hàng -> CANCELED, phạt 40% của 1000 = 400 (cộng cho seller -> 1900), hoàn 1600 cho winner (-> 8100)
    BigDecimal penalty = auctionManager.forfeitAuction(auctionForfeit.getId(), winner.getId());
    assertEquals(0, new BigDecimal("400").compareTo(penalty));
    assertEquals(AuctionStatus.CANCELED, auctionForfeit.getStatus());
    assertEquals(0, new BigDecimal("8100").compareTo(winner.getBalance()));
    assertEquals(0, new BigDecimal("1900").compareTo(seller.getRevenue()));
    assertThrows(IllegalAuctionStateException.class,
        () -> auctionManager.forfeitAuction(auctionForfeit.getId(), winner.getId()));
  }

  /** Kiểm tra tickLifecycle tự chuyển PENDING -> RUNNING và RUNNING/PENDING quá hạn -> FINISHED/CANCELED. */
  @Test
  @DisplayName("tickLifecycle: tự chuyển trạng thái PENDING -> RUNNING -> FINISHED/CANCELED và cộng doanh thu")
  void testTickLifecycleTransitions() {
    User seller = userManager.register("seller", "pass123", "seller@test.com", "Seller", Role.NORMAL);
    User bidder = userManager.register("bidder", "pass123", "bidder@test.com", "Bidder", Role.NORMAL);
    InMemoryAuctionDao dao = new InMemoryAuctionDao();
    auctionManager.setAuctionDao(dao);

    LocalDateTime now = LocalDateTime.now();

    // 1. PENDING đã tới startTime, chưa tới endTime -> chuyển sang RUNNING
    Auction toStart = new Auction(
        "item-1", seller.getId(), new BigDecimal("100"), new BigDecimal("10"),
        now.minusSeconds(5), now.plusMinutes(5));
    dao.save(toStart);

    // 2. RUNNING đã hết hạn, không có bid -> chuyển sang CANCELED
    Auction expiredNoBid = new Auction(
        "item-2", seller.getId(), new BigDecimal("200"), new BigDecimal("10"),
        now.minusMinutes(10), now.minusSeconds(2));
    expiredNoBid.setStatus(AuctionStatus.RUNNING);
    dao.save(expiredNoBid);

    // 3. RUNNING có người thắng và đã hết hạn -> chuyển sang FINISHED và cộng doanh thu
    Auction expiredWithWinner = spy(new Auction(
        "item-3", seller.getId(), new BigDecimal("300"), new BigDecimal("20"),
        now.minusMinutes(5), now.plusSeconds(30)));
    expiredWithWinner.setStatus(AuctionStatus.RUNNING);
    expiredWithWinner.placeBid(bidder.getId(), new BigDecimal("350"));
    doReturn(now.minusSeconds(1)).when(expiredWithWinner).getEndTime();
    dao.save(expiredWithWinner);

    // 4. PENDING nhưng đã qua luôn endTime -> chuyển thẳng sang CANCELED
    Auction missedWindow = new Auction(
        "item-4", seller.getId(), new BigDecimal("400"), new BigDecimal("20"),
        now.minusMinutes(10), now.minusMinutes(1));
    dao.save(missedWindow);

    auctionManager.tickLifecycle();

    assertEquals(AuctionStatus.RUNNING, toStart.getStatus());
    assertEquals(AuctionStatus.CANCELED, expiredNoBid.getStatus());
    assertEquals(AuctionStatus.FINISHED, expiredWithWinner.getStatus());
    assertEquals(AuctionStatus.CANCELED, missedWindow.getStatus());
    assertEquals(0, BigDecimal.ZERO.compareTo(seller.getRevenue()));

    verify(observer, never()).onAuctionClosed(toStart);
    verify(observer, times(1)).onAuctionClosed(expiredNoBid);
    verify(observer, times(1)).onAuctionClosed(expiredWithWinner);
    verify(observer, times(1)).onAuctionClosed(missedWindow);
  }

  /** Kiểm tra lỗi từ một Observer không chặn thông báo tới Observer khác và kiểm tra tiêm DAO mock. */
  @Test
  @DisplayName("Observer fault isolation, Mockito AuctionDao injection và lifecycle scheduler idempotent")
  void testObserverIsolationDaoMockAndScheduler() {
    AuctionObserver failingObserver = mock(AuctionObserver.class);
    AuctionObserver healthyObserver = mock(AuctionObserver.class);
    doThrow(new RuntimeException("Socket closed")).when(failingObserver).onAuctionClosed(any());

    auctionManager.reset();
    auctionManager.addObserver(failingObserver);
    auctionManager.addObserver(healthyObserver);

    User seller = userManager.register("seller", "pass123", "seller@test.com", "Seller", Role.NORMAL);
    Item item = itemManager.createItem(
        ItemCategory.OTHER, "Sách cũ", "Bản in đầu", seller.getId(),
        new BigDecimal("100"), ItemCondition.USED, Map.of());
    LocalDateTime now = LocalDateTime.now();
    Auction auction = auctionManager.createAuction(
        item.getId(), seller.getId(), new BigDecimal("10"),
        now.minusMinutes(1), now.plusMinutes(5));

    auctionManager.closeAuction(auction.getId(), seller.getId(), false);
    verify(failingObserver, times(1)).onAuctionClosed(auction);
    verify(healthyObserver, times(1)).onAuctionClosed(auction);

    // Gọi startLifecycleScheduler nhiều lần vẫn an toàn và reset dừng sạch scheduler
    auctionManager.startLifecycleScheduler();
    auctionManager.startLifecycleScheduler();
    auctionManager.reset();
    assertTrue(auctionManager.getObservers().isEmpty());

    // Tiêm AuctionDao mock để xác minh ủy quyền findById / count
    AuctionDao mockDao = mock(AuctionDao.class);
    when(mockDao.findById("a-1")).thenReturn(Optional.of(auction));
    when(mockDao.count()).thenReturn(7);
    auctionManager.setAuctionDao(mockDao);

    assertTrue(auctionManager.findById("a-1").isPresent());
    assertEquals(7, auctionManager.count());
    verify(mockDao).findById("a-1");
    verify(mockDao).count();
  }
}
