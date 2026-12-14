package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.team.auction.config.AppConfig;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.BidStatus;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionClosedException;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.model.exception.InsufficientBalanceException;
import com.team.auction.model.exception.InvalidBidException;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.persistence.dao.InMemoryAuctionDao;
import com.team.auction.persistence.dao.InMemoryUserDao;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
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
 * Mục tiêu: Kiểm thử đơn vị cho BidManager gồm đặt giá thủ công, hoàn tiền, Auto-Bid, Anti-Sniping và đồng thời.
 * Lý do: Xác nhận thứ tự khóa L2 -> L1 -> L2 -> L3, rollback số dư khi lỗi và phát sự kiện AuctionObserver.
 * Triển khai: Dùng TestUser/TestAuction giả lập các hàm của tầng Model và Mockito cho AuctionObserver.
 */
class BidManagerTest {

  private BidManager bidManager;
  private AuctionManager auctionManager;
  private UserManager userManager;
  private InMemoryUserDao userDao;
  private InMemoryAuctionDao auctionDao;
  private AuctionObserver observer;

  /** Khởi tạo DAO sạch và reset các Manager trước mỗi bài test. */
  @BeforeEach
  void setUp() {
    bidManager = BidManager.getInstance();
    auctionManager = AuctionManager.getInstance();
    userManager = UserManager.getInstance();

    bidManager.reset();
    auctionManager.reset();
    userManager.reset();

    userDao = new InMemoryUserDao();
    auctionDao = new InMemoryAuctionDao();
    userManager.setUserDao(userDao);
    auctionManager.setAuctionDao(auctionDao);

    observer = mock(AuctionObserver.class);
    auctionManager.addObserver(observer);
  }

  /** Dọn dẹp trạng thái các Singleton Manager sau mỗi bài test. */
  @AfterEach
  void tearDown() {
    bidManager.reset();
    auctionManager.reset();
    userManager.reset();
  }

  /** Kiểm tra đặt giá hợp lệ, hoàn tiền người bị vượt giá, đánh dấu OUTBID và rollback khi lỗi. */
  @Test
  @DisplayName("placeBid: tạm giữ tiền, hoàn tiền người bị vượt, đánh dấu OUTBID và rollback khi lỗi")
  void testPlaceBidRefundAndRollback() {
    TestUser seller = createUser("seller", "1000");
    TestUser alice = createUser("alice", "1000");
    TestUser bob = createUser("bob", "1000");
    TestAuction auction = createRunningAuction(seller.getId(), "100", "20", 300);

    BidTransaction bid1 = bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));
    assertEquals(0, new BigDecimal("900").compareTo(alice.getBalance()));
    assertEquals(alice.getId(), auction.getCurrentWinnerId());

    BidTransaction bid2 = bidManager.placeBid(auction.getId(), bob.getId(), new BigDecimal("120"));
    assertEquals(0, new BigDecimal("1000").compareTo(alice.getBalance()));
    assertEquals(0, new BigDecimal("880").compareTo(bob.getBalance()));
    assertEquals(BidStatus.OUTBID, bid1.getStatus());
    assertEquals(BidStatus.VALID, bid2.getStatus());
    assertEquals(2, bidManager.getBidHistory(auction.getId()).size());

    // Đặt giá thấp hơn bước nhảy tối thiểu -> phải hoàn lại tiền vừa tạm giữ của Alice
    assertThrows(InvalidBidException.class,
        () -> bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("130")));
    assertEquals(0, new BigDecimal("1000").compareTo(alice.getBalance()));

    // Người bán tự đặt giá, thiếu số dư, tài khoản bị khóa và phiên đã đóng
    assertThrows(InvalidBidException.class,
        () -> bidManager.placeBid(auction.getId(), seller.getId(), new BigDecimal("200")));
    assertThrows(InsufficientBalanceException.class,
        () -> bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("2000")));

    alice.setStatus(UserStatus.BANNED);
    assertThrows(AuthenticationException.class,
        () -> bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("200")));

    auction.setStatus(AuctionStatus.FINISHED);
    assertThrows(AuctionClosedException.class,
        () -> bidManager.placeBid(auction.getId(), bob.getId(), new BigDecimal("200")));

    verify(observer, times(2)).onBidPlaced(eq(auction), any(BidTransaction.class));
  }

  /** Kiểm tra Anti-Sniping tự gia hạn thời gian kết thúc khi có bid trong ngưỡng giây cuối. */
  @Test
  @DisplayName("placeBid: kích hoạt Anti-Sniping gia hạn endTime và gọi onAuctionExtended")
  void testAntiSnipingExtension() {
    TestUser seller = createUser("seller", "1000");
    TestUser alice = createUser("alice", "1000");
    TestAuction auction = createRunningAuction(
        seller.getId(), "100", "10", AppConfig.SNIPING_THRESHOLD_SECONDS - 5);
    LocalDateTime originalEnd = auction.getEndTime();

    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));

    assertEquals(originalEnd.plusSeconds(AppConfig.SNIPING_EXTENSION_SECONDS), auction.getEndTime());
    verify(observer, times(1)).onAuctionExtended(eq(auction), eq(auction.getEndTime()));
  }

  /** Kiểm tra Auto-Bid tự động nâng giá qua lại giữa hai người dùng và dừng đúng mức tối đa. */
  @Test
  @DisplayName("setAutoBid / cancelAutoBid: tự nâng giá giữa nhiều người và hủy chính xác")
  void testAutoBidCompetitionAndCancel() {
    TestUser seller = createUser("seller", "1000");
    TestUser alice = createUser("alice", "1000");
    TestUser bob = createUser("bob", "1000");
    TestAuction auction = createRunningAuction(seller.getId(), "100", "10", 300);

    // Alice đặt tay 100, Bob cài Auto-Bid tối đa 150 -> Bob tự nâng lên 110
    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));
    bidManager.setAutoBid(auction.getId(), bob.getId(), new BigDecimal("150"));
    assertEquals(bob.getId(), auction.getCurrentWinnerId());
    assertEquals(0, new BigDecimal("110").compareTo(auction.getCurrentPrice()));
    assertEquals(0, new BigDecimal("1000").compareTo(alice.getBalance()));
    assertEquals(0, new BigDecimal("890").compareTo(bob.getBalance()));

    // Alice cài Auto-Bid tối đa 130 -> đấu tới 130 thì Bob thắng (Alice max 130 không theo được 140)
    bidManager.setAutoBid(auction.getId(), alice.getId(), new BigDecimal("130"));
    assertEquals(bob.getId(), auction.getCurrentWinnerId());
    assertEquals(0, new BigDecimal("130").compareTo(auction.getCurrentPrice()));
    assertEquals(0, new BigDecimal("1000").compareTo(alice.getBalance()));
    assertEquals(0, new BigDecimal("870").compareTo(bob.getBalance()));

    // Hủy Auto-Bid của Bob -> Alice đặt tay 160 sẽ giữ vị trí dẫn đầu
    bidManager.cancelAutoBid(auction.getId(), bob.getId());
    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("160"));
    assertEquals(alice.getId(), auction.getCurrentWinnerId());
    assertEquals(0, new BigDecimal("160").compareTo(auction.getCurrentPrice()));
    assertEquals(0, new BigDecimal("1000").compareTo(bob.getBalance()));
    assertEquals(0, new BigDecimal("840").compareTo(alice.getBalance()));
  }

  /** Kiểm tra nhiều luồng đặt giá đồng thời không deadlock và bảo toàn tổng số dư hệ thống. */
  @Test
  @DisplayName("placeBid đồng thời: không deadlock, không lost update, bảo toàn tổng số dư")
  void testConcurrentBiddingPreservesBalances() throws InterruptedException {
    TestUser seller = createUser("seller", "0");
    int bidderCount = 12;
    BigDecimal initialBalance = new BigDecimal("10000");
    TestUser[] bidders = new TestUser[bidderCount];
    for (int i = 0; i < bidderCount; i++) {
      bidders[i] = createUser("bidder-" + i, initialBalance.toPlainString());
    }
    TestAuction auction = createRunningAuction(seller.getId(), "100", "10", 300);

    ExecutorService executor = Executors.newFixedThreadPool(bidderCount);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(bidderCount);
    AtomicInteger accepted = new AtomicInteger(0);

    for (int i = 0; i < bidderCount; i++) {
      final TestUser bidder = bidders[i];
      final BigDecimal bidAmount = BigDecimal.valueOf(100L + (i + 1L) * 20L);
      executor.submit(() -> {
        try {
          start.await();
          bidManager.placeBid(auction.getId(), bidder.getId(), bidAmount);
          accepted.incrementAndGet();
        } catch (InvalidBidException ignored) {
          // Luồng đến sau đặt mức thấp hơn giá hiện tại là hợp lệ trong kịch bản đua giá.
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        } finally {
          done.countDown();
        }
      });
    }

    start.countDown();
    assertTrue(done.await(5, TimeUnit.SECONDS));
    executor.shutdown();

    assertTrue(accepted.get() >= 1);
    assertEquals(accepted.get(), auction.getTotalBids());
    assertEquals(accepted.get(), bidManager.getBidHistory(auction.getId()).size());
    List<BidTransaction> history = bidManager.getBidHistory(auction.getId());
    List<BidTransaction> validBids = history.stream()
        .filter(bid -> bid.getStatus() == BidStatus.VALID)
        .toList();
    assertEquals(1, validBids.size());
    assertEquals(auction.getCurrentWinnerId(), validBids.get(0).getBidderId());
    assertEquals(0, auction.getCurrentPrice().compareTo(validBids.get(0).getAmount()));
    assertTrue(history.stream().filter(bid -> bid != validBids.get(0))
        .allMatch(bid -> bid.getStatus() == BidStatus.OUTBID));

    BigDecimal totalRemainingBalance = BigDecimal.ZERO;
    for (TestUser bidder : bidders) {
      totalRemainingBalance = totalRemainingBalance.add(bidder.getBalance());
    }
    BigDecimal expectedTotal = initialBalance
        .multiply(BigDecimal.valueOf(bidderCount))
        .subtract(auction.getCurrentPrice());
    assertEquals(0, expectedTotal.compareTo(totalRemainingBalance));
  }

  /** Kiểm tra người đang dẫn đầu chỉ cần tạm giữ phần tăng thêm khi tự nâng giá. */
  @Test
  @DisplayName("placeBid: người dẫn đầu tự nâng giá chỉ giữ phần chênh lệch")
  void testLeaderRaisesOwnBidUsingOnlyDifference() {
    TestUser seller = createUser("seller", "0");
    TestUser alice = createUser("alice", "110");
    TestAuction auction = createRunningAuction(seller.getId(), "100", "10", 300);

    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));
    BidTransaction raised = bidManager.placeBid(
        auction.getId(), alice.getId(), new BigDecimal("110"));

    assertEquals(0, BigDecimal.ZERO.compareTo(alice.getBalance()));
    assertEquals(alice.getId(), auction.getCurrentWinnerId());
    assertEquals(0, new BigDecimal("110").compareTo(auction.getCurrentPrice()));
    assertEquals(BidStatus.OUTBID, bidManager.getBidHistory(auction.getId()).get(0).getStatus());
    assertEquals(BidStatus.VALID, raised.getStatus());
  }

  /** Kiểm tra nhiều luồng đặt giá + Auto-Bid đồng thời dùng Entity User/Auction thật không deadlock và bảo toàn số dư. */
  @Test
  @DisplayName("Đặt giá + Auto-Bid đồng thời với Entity thật: không deadlock, bảo toàn số dư ví")
  void testConcurrentManualAndAutoBidWithRealEntities() throws InterruptedException {
    User seller = userManager.register("realSeller", "pass123", "rs@test.com", "Seller", Role.NORMAL);
    int bidderCount = 10;
    BigDecimal initialBalance = new BigDecimal("50000");
    User[] bidders = new User[bidderCount];
    for (int i = 0; i < bidderCount; i++) {
      bidders[i] = userManager.register(
          "realBidder" + i, "pass123", "rb" + i + "@test.com", "Bidder " + i, Role.NORMAL);
      userManager.topUp(bidders[i].getId(), initialBalance);
    }

    LocalDateTime now = LocalDateTime.now();
    Auction auction = new Auction(
        "real-item-1", seller.getId(), new BigDecimal("1000"), new BigDecimal("100"),
        now.minusMinutes(1), now.plusMinutes(5));
    auction.setStatus(AuctionStatus.RUNNING);
    auctionDao.save(auction);

    ExecutorService executor = Executors.newFixedThreadPool(bidderCount);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(bidderCount);

    for (int i = 0; i < bidderCount; i++) {
      final int idx = i;
      final User bidder = bidders[i];
      executor.submit(() -> {
        try {
          start.await();
          if (idx % 3 == 0) {
            bidManager.setAutoBid(
                auction.getId(), bidder.getId(), BigDecimal.valueOf(2000L + idx * 500L));
          } else {
            bidManager.placeBid(
                auction.getId(), bidder.getId(), BigDecimal.valueOf(1000L + (idx + 1L) * 300L));
          }
        } catch (InvalidBidException | InsufficientBalanceException ignored) {
          // Chấp nhận từ chối hợp lệ khi giá đã bị luồng khác đẩy cao hơn.
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        } finally {
          done.countDown();
        }
      });
    }

    start.countDown();
    assertTrue(done.await(5, TimeUnit.SECONDS));
    executor.shutdown();

    assertTrue(auction.getTotalBids() >= 1);
    assertEquals(auction.getTotalBids(), bidManager.getBidHistory(auction.getId()).size());

    BigDecimal totalRemaining = BigDecimal.ZERO;
    for (User bidder : bidders) {
      totalRemaining = totalRemaining.add(bidder.getBalance());
    }
    BigDecimal expectedTotal = initialBalance
        .multiply(BigDecimal.valueOf(bidderCount))
        .subtract(auction.getCurrentPrice());
    assertEquals(0, expectedTotal.compareTo(totalRemaining));
  }

  /** Kiểm tra người đang dẫn đầu đặt lại giá <= giá hiện tại vẫn ném InvalidBidException (không lỗi release(0)). */
  @Test
  @DisplayName("Người dẫn đầu đặt giá không hợp lệ: ném InvalidBidException và giữ nguyên số dư")
  void testCurrentLeaderInvalidBidDoesNotFailOnZeroRelease() {
    User seller = userManager.register("leaderSeller", "pass123", "ls@test.com", "Seller", Role.NORMAL);
    User alice = userManager.register("leaderAlice", "pass123", "la@test.com", "Alice", Role.NORMAL);
    userManager.topUp(alice.getId(), new BigDecimal("500"));

    LocalDateTime now = LocalDateTime.now();
    Auction auction = new Auction(
        "item-zero-release", seller.getId(), new BigDecimal("100"), new BigDecimal("20"),
        now.minusMinutes(1), now.plusMinutes(5));
    auction.setStatus(AuctionStatus.RUNNING);
    auctionDao.save(auction);

    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));
    assertEquals(0, new BigDecimal("400").compareTo(alice.getBalance()));

    assertThrows(InvalidBidException.class,
        () -> bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100")));
    assertEquals(0, new BigDecimal("400").compareTo(alice.getBalance()));
  }

  /** Kiểm tra cạnh tranh Auto-Bid cách 900 bước nhảy được tính trực tiếp, không tạo 900 lượt bid hay 900 broadcast. */
  @Test
  @DisplayName("Auto-Bid 900 bước nhảy: giải quyết trực tiếp nhanh, không phát hàng trăm broadcast thừa")
  void testAutoBid900StepsResolvesDirectlyWithoutLag() {
    TestUser seller = createUser("seller900", "0");
    TestUser alice = createUser("alice900", "100000");
    TestUser bob = createUser("bob900", "100000");
    TestAuction auction = createRunningAuction(seller.getId(), "100", "10", 300);

    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));
    bidManager.setAutoBid(auction.getId(), bob.getId(), new BigDecimal("10000"));
    bidManager.setAutoBid(auction.getId(), alice.getId(), new BigDecimal("9100"));

    assertEquals(bob.getId(), auction.getCurrentWinnerId());
    assertEquals(0, new BigDecimal("9110").compareTo(auction.getCurrentPrice()));
    assertEquals(0, new BigDecimal("100000").compareTo(alice.getBalance()));
    assertEquals(0, new BigDecimal("90890").compareTo(bob.getBalance()));

    List<BidTransaction> history = bidManager.getBidHistory(auction.getId());
    assertTrue(history.size() <= 5, "Không được phát sinh hàng trăm lượt bid trung gian: " + history.size());
    long validCount = history.stream().filter(b -> b.getStatus() == BidStatus.VALID).count();
    assertEquals(1, validCount);
  }

  /** Kiểm tra Auto-Bid hỗ trợ bước nhảy tùy chỉnh step >= minBidStep và từ chối step nhỏ hơn minBidStep. */
  @Test
  @DisplayName("setAutoBid với step tùy chỉnh: từ chối step < minBidStep và nâng giá đúng bước nhảy")
  void testAutoBidWithCustomStep() {
    TestUser seller = createUser("sellerStep", "0");
    TestUser alice = createUser("aliceStep", "5000");
    TestUser bob = createUser("bobStep", "5000");
    TestAuction auction = createRunningAuction(seller.getId(), "100", "10", 300);

    bidManager.placeBid(auction.getId(), alice.getId(), new BigDecimal("100"));
    assertThrows(InvalidBidException.class,
        () -> bidManager.setAutoBid(auction.getId(), bob.getId(), new BigDecimal("500"), new BigDecimal("5")));

    bidManager.setAutoBid(auction.getId(), bob.getId(), new BigDecimal("500"), new BigDecimal("50"));
    assertEquals(bob.getId(), auction.getCurrentWinnerId());
    assertEquals(0, new BigDecimal("150").compareTo(auction.getCurrentPrice()));
  }

  /** Tạo và lưu một người dùng test với số dư khởi tạo. */
  private TestUser createUser(String username, String balance) {
    TestUser user = new TestUser(username, new BigDecimal(balance));
    userDao.save(user);
    return user;
  }

  /** Tạo và lưu một phiên đấu giá đang RUNNING với thời gian còn lại chỉ định. */
  private TestAuction createRunningAuction(String sellerId, String startingPrice,
      String minBidStep, int remainingSeconds) {
    LocalDateTime now = LocalDateTime.now();
    TestAuction auction = new TestAuction(
        "item-1", sellerId, new BigDecimal(startingPrice), new BigDecimal(minBidStep),
        now.minusMinutes(5), now.plusSeconds(remainingSeconds));
    auction.setStatus(AuctionStatus.RUNNING);
    auctionDao.save(auction);
    return auction;
  }

  /** Lớp User giả lập tryReserve/release an toàn luồng phục vụ test BidManager độc lập. */
  private static final class TestUser extends User {

    /** Khởi tạo TestUser với username và số dư ban đầu. */
    private TestUser(String username, BigDecimal initialBalance) {
      super(username, "h", "s", username + "@test.local", username, Role.NORMAL);
      setBalance(initialBalance);
    }

    /** Tạm giữ số dư nguyên tử trên monitor L2 của TestUser. */
    @Override
    public synchronized boolean tryReserve(BigDecimal amount) {
      if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0
          || getBalance().compareTo(amount) < 0) {
        return false;
      }
      setBalance(getBalance().subtract(amount));
      return true;
    }

    /** Hoàn trả số dư nguyên tử trên monitor L2 của TestUser. */
    @Override
    public synchronized void release(BigDecimal amount) {
      if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
        setBalance(getBalance().add(amount));
      }
    }
  }

  /** Lớp Auction giả lập placeBid/extend trên lock L1 phục vụ test BidManager độc lập. */
  private static final class TestAuction extends Auction {

    private BigDecimal price;
    private String winnerId;
    private int bids;
    private LocalDateTime customEndTime;

    /** Khởi tạo TestAuction với thông số giá và khung thời gian. */
    private TestAuction(String itemId, String sellerId, BigDecimal startingPrice,
        BigDecimal minBidStep, LocalDateTime startTime, LocalDateTime endTime) {
      super(itemId, sellerId, startingPrice, minBidStep, startTime, endTime);
      this.price = startingPrice;
      this.customEndTime = endTime;
    }

    /** Thực hiện kiểm tra bước giá và cập nhật trạng thái đặt giá trong lock L1. */
    @Override
    public BidTransaction placeBid(String bidderId, BigDecimal amount) {
      getLock().lock();
      try {
        BigDecimal minRequired = bids == 0 ? price : price.add(getMinBidStep());
        if (amount.compareTo(minRequired) < 0) {
          throw new InvalidBidException("Giá đặt phải >= " + minRequired);
        }
        this.price = amount;
        this.winnerId = bidderId;
        this.bids++;
        return new BidTransaction(getId(), bidderId, amount);
      } finally {
        getLock().unlock();
      }
    }

    /** Gia hạn thời gian kết thúc phiên thêm extensionSeconds giây. */
    @Override
    public void extend(int extensionSeconds) {
      getLock().lock();
      try {
        this.customEndTime = this.customEndTime.plusSeconds(extensionSeconds);
      } finally {
        getLock().unlock();
      }
    }

    /** Lấy giá hiện tại của phiên đấu giá test. */
    @Override
    public BigDecimal getCurrentPrice() {
      return price;
    }

    /** Lấy mã người dẫn đầu hiện tại của phiên đấu giá test. */
    @Override
    public String getCurrentWinnerId() {
      return winnerId;
    }

    /** Lấy tổng số lượt đặt giá của phiên đấu giá test. */
    @Override
    public int getTotalBids() {
      return bids;
    }

    /** Lấy thời điểm kết thúc hiện tại của phiên đấu giá test. */
    @Override
    public LocalDateTime getEndTime() {
      return customEndTime;
    }
  }
}
