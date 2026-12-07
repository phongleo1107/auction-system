package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.exception.AuctionClosedException;
import com.team.auction.model.exception.IllegalAuctionStateException;
import com.team.auction.model.exception.InvalidBidException;
import com.team.auction.util.JsonHelper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho Auction.placeBid và vòng đời trạng thái AuctionStatus.
 * Lý do: Xác nhận logic đặt giá, kiểm tra bước giá, trạng thái phiên và đồng bộ đa luồng của Toàn trên khung mới.
 * Triển khai: Chuyển thể bộ test gốc của Toàn sang BigDecimal và ReentrantLock.
 */
class AuctionModelTest {

  private Auction auction;
  private Item item;
  private String sellerId;
  private String bidder1Id;
  private String bidder2Id;

  /** Khởi tạo sản phẩm và phiên đấu giá mẫu trước mỗi test case. */
  @BeforeEach
  void setUp() {
    sellerId = "SELLER-01";
    bidder1Id = "BIDDER-01";
    bidder2Id = "BIDDER-02";
    item = new Art(
        "Tranh Sơn Dầu",
        "Mô tả tác phẩm",
        sellerId,
        new BigDecimal("100"),
        ItemCondition.NEW,
        "Họa sĩ A",
        2024,
        "Sơn dầu");
    LocalDateTime now = LocalDateTime.now();
    auction = new Auction(
        item.getId(),
        sellerId,
        item.getStartingPrice(),
        new BigDecimal("10"),
        now.minusMinutes(1),
        now.plusMinutes(30));
  }

  /** Kiểm tra đặt giá hợp lệ cập nhật nhất quán giá hiện tại, người dẫn đầu và tổng số lượt bid. */
  @Test
  @DisplayName("Đặt giá hợp lệ phải cập nhật nhất quán giá, người thắng và tổng lượt bid")
  void testPlaceBidValidUpdatesStateConsistently() {
    auction.transitionTo(AuctionStatus.RUNNING);

    BidTransaction tx1 = auction.placeBid(bidder1Id, new BigDecimal("150"));
    assertNotNull(tx1);
    assertEquals(0, new BigDecimal("150").compareTo(auction.getCurrentPrice()));
    assertEquals(bidder1Id, auction.getCurrentWinnerId());
    assertEquals(1, auction.getTotalBids());

    BidTransaction tx2 = auction.placeBid("  " + bidder2Id + "  ", new BigDecimal("220"));
    assertNotNull(tx2);
    assertEquals(0, new BigDecimal("220").compareTo(auction.getCurrentPrice()));
    assertEquals(bidder2Id, auction.getCurrentWinnerId());
    assertEquals(bidder2Id, tx2.getBidderId());
    assertEquals(2, auction.getTotalBids());
  }

  /** Kiểm tra các mức giá không hợp lệ hoặc người bán tự đặt giá phải ném InvalidBidException. */
  @Test
  @DisplayName("Đặt giá không đạt bước giá tối thiểu, <= 0, null hoặc seller tự bid phải ném InvalidBidException")
  void testPlaceBidInvalidAmountOrBidderThrowsInvalidBidException() {
    auction.transitionTo(AuctionStatus.RUNNING);
    auction.placeBid(bidder1Id, new BigDecimal("150"));

    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2Id, new BigDecimal("150")));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2Id, new BigDecimal("159")));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2Id, BigDecimal.ZERO));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2Id, new BigDecimal("-50")));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2Id, null));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(sellerId, new BigDecimal("200")));
    assertThrows(InvalidBidException.class, () -> auction.placeBid("  " + sellerId + "  ", new BigDecimal("200")));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(null, new BigDecimal("200")));
    assertThrows(InvalidBidException.class, () -> auction.placeBid("   ", new BigDecimal("200")));

    assertEquals(0, new BigDecimal("150").compareTo(auction.getCurrentPrice()));
    assertEquals(bidder1Id, auction.getCurrentWinnerId());
    assertEquals(1, auction.getTotalBids());
  }

  /** Kiểm tra phiên không ở trạng thái RUNNING phải ném AuctionClosedException khi đặt giá. */
  @Test
  @DisplayName("Phiên không ở trạng thái RUNNING phải ném AuctionClosedException")
  void testPlaceBidNotRunningThrowsAuctionClosedException() {
    assertThrows(AuctionClosedException.class,
        () -> auction.placeBid(bidder1Id, new BigDecimal("150")));

    auction.transitionTo(AuctionStatus.RUNNING);
    auction.placeBid(bidder1Id, new BigDecimal("150"));
    auction.transitionTo(AuctionStatus.FINISHED);
    assertThrows(AuctionClosedException.class,
        () -> auction.placeBid(bidder2Id, new BigDecimal("200")));

    auction.transitionTo(AuctionStatus.PAID);
    assertThrows(AuctionClosedException.class,
        () -> auction.placeBid(bidder2Id, new BigDecimal("250")));

    LocalDateTime now = LocalDateTime.now();
    Auction canceledAuction = new Auction(
        item.getId(), sellerId, new BigDecimal("100"), new BigDecimal("10"),
        now.minusMinutes(1), now.plusMinutes(10));
    canceledAuction.transitionTo(AuctionStatus.CANCELED);
    assertThrows(AuctionClosedException.class,
        () -> canceledAuction.placeBid(bidder1Id, new BigDecimal("150")));
  }

  /** Kiểm tra State Machine chặn các bước chuyển trạng thái bất hợp lệ. */
  @Test
  @DisplayName("Chặn các bước chuyển trạng thái sai vòng đời AuctionStatus")
  void testStatusTransitionsInvalidThrowsIllegalAuctionStateException() {
    assertThrows(IllegalAuctionStateException.class,
        () -> auction.transitionTo(AuctionStatus.FINISHED));
    assertThrows(IllegalAuctionStateException.class,
        () -> auction.transitionTo(AuctionStatus.PAID));

    auction.transitionTo(AuctionStatus.RUNNING);
    auction.transitionTo(AuctionStatus.FINISHED);
    assertThrows(IllegalAuctionStateException.class,
        () -> auction.transitionTo(AuctionStatus.PAID));
    assertThrows(IllegalAuctionStateException.class,
        () -> auction.transitionTo(AuctionStatus.RUNNING));
    assertThrows(IllegalAuctionStateException.class,
        () -> auction.transitionTo(AuctionStatus.PENDING));

    LocalDateTime now = LocalDateTime.now();
    Auction canceled = new Auction(
        item.getId(), sellerId, new BigDecimal("100"), new BigDecimal("10"),
        now.minusMinutes(1), now.plusMinutes(10));
    canceled.transitionTo(AuctionStatus.CANCELED);
    assertThrows(IllegalAuctionStateException.class,
        () -> canceled.transitionTo(AuctionStatus.RUNNING));
  }

  /** Kiểm tra nhiều luồng đặt giá đồng thời vẫn giữ đúng người thắng có mức giá cao nhất. */
  @Test
  @DisplayName("Nhiều luồng đặt giá đồng thời vẫn giữ đúng người thắng có giá cao nhất")
  void testPlaceBidConcurrentThreadsPreservesInvariant() throws InterruptedException {
    auction.transitionTo(AuctionStatus.RUNNING);
    int threadCount = 20;
    ExecutorService executor = Executors.newFixedThreadPool(threadCount);
    CountDownLatch readyLatch = new CountDownLatch(threadCount);
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(threadCount);

    for (int i = 1; i <= threadCount; i++) {
      final int index = i;
      final BigDecimal bidAmount = BigDecimal.valueOf(100L + index * 10L);
      final String bidderId = "B-" + index;

      executor.submit(() -> {
        readyLatch.countDown();
        try {
          startLatch.await();
          auction.placeBid(bidderId, bidAmount);
        } catch (Exception ignored) {
          // Luồng giá thấp hơn đến sau bị từ chối bởi InvalidBidException là đúng kỳ vọng.
        } finally {
          doneLatch.countDown();
        }
      });
    }

    readyLatch.await();
    startLatch.countDown();
    assertTrue(doneLatch.await(5, TimeUnit.SECONDS));
    executor.shutdown();

    assertEquals(0, new BigDecimal("300").compareTo(auction.getCurrentPrice()));
    assertEquals("B-20", auction.getCurrentWinnerId());
    assertTrue(auction.getTotalBids() >= 1);
  }

  /** Kiểm tra Auction.extend gia hạn đúng số giây và chặn trạng thái/tham số không hợp lệ. */
  @Test
  @DisplayName("Gia hạn phiên RUNNING cộng đúng số giây và chặn trạng thái/giá trị không hợp lệ")
  void testExtendAndAntiSnipingQueries() {
    assertFalse(auction.isActive());
    assertEquals(0L, auction.getRemainingSeconds());
    assertThrows(IllegalAuctionStateException.class, () -> auction.extend(60));
    assertThrows(IllegalArgumentException.class, () -> auction.extend(0));
    assertThrows(IllegalArgumentException.class, () -> auction.extend(-5));

    auction.transitionTo(AuctionStatus.RUNNING);
    assertTrue(auction.isActive());
    assertTrue(auction.getRemainingSeconds() > 0);
    assertEquals(0, new BigDecimal("100").compareTo(auction.minNextBid()));

    LocalDateTime beforeExtend = auction.getEndTime();
    auction.extend(60);
    assertEquals(beforeExtend.plusSeconds(60), auction.getEndTime());

    auction.placeBid(bidder1Id, new BigDecimal("100"));
    assertEquals(0, new BigDecimal("110").compareTo(auction.minNextBid()));

    LocalDateTime now = LocalDateTime.now();
    Auction snipingAuction = new Auction(
        item.getId(), sellerId, new BigDecimal("100"), new BigDecimal("10"),
        now.minusMinutes(1), now.plusSeconds(20));
    snipingAuction.transitionTo(AuctionStatus.RUNNING);
    assertTrue(snipingAuction.isInSnipingWindow(30));
    assertFalse(snipingAuction.isInSnipingWindow(0));
  }

  /** Kiểm tra Auction tuần tự và giải tuần tự JSON an toàn qua JsonHelper mà không lỗi khóa ReentrantLock. */
  @Test
  @DisplayName("Auction tuần tự và giải tuần tự JSON qua JsonHelper vẫn giữ khóa ReentrantLock hoạt động")
  void testAuctionJsonSerialization() {
    assertThrows(IllegalAuctionStateException.class, () -> auction.setStatus(null));

    auction.transitionTo(AuctionStatus.RUNNING);
    auction.placeBid(bidder1Id, new BigDecimal("120"));

    String json = JsonHelper.toJson(auction);
    assertNotNull(json);
    assertTrue(json.contains(auction.getId()));
    assertTrue(json.contains("120"));
    assertTrue(json.contains("RUNNING"));

    Auction deserialized = JsonHelper.fromJson(json, Auction.class);
    assertNotNull(deserialized);
    assertEquals(auction.getId(), deserialized.getId());
    assertEquals(0, new BigDecimal("120").compareTo(deserialized.getCurrentPrice()));
    assertEquals(bidder1Id, deserialized.getCurrentWinnerId());
    assertEquals(AuctionStatus.RUNNING, deserialized.getStatus());
    assertNotNull(deserialized.getLock());
    LocalDateTime endBefore = deserialized.getEndTime();
    deserialized.extend(30);
    assertEquals(endBefore.plusSeconds(30), deserialized.getEndTime());
  }

  /** Kiểm tra Auction.getSnapshot trả về ảnh chụp nhất quán trước, sau đặt giá và dưới đa luồng. */
  @Test
  @DisplayName("Auction.getSnapshot nhất quán tuyệt đối trong Auction.lock cả khi có đặt giá và gia hạn đồng thời")
  void testGetSnapshotConsistency() throws InterruptedException {
    auction.transitionTo(AuctionStatus.RUNNING);

    Auction.Snapshot initial = auction.getSnapshot();
    assertEquals(0, new BigDecimal("100").compareTo(initial.currentPrice()));
    assertNull(initial.currentWinnerId());
    assertEquals(0, initial.totalBids());
    assertEquals(auction.getEndTime(), initial.endTime());
    assertEquals(0, new BigDecimal("100").compareTo(initial.minNextBid()));

    auction.placeBid(bidder1Id, new BigDecimal("100"));
    LocalDateTime beforeExtend = auction.getEndTime();
    auction.extend(30);

    Auction.Snapshot afterFirstBid = auction.getSnapshot();
    assertEquals(0, new BigDecimal("100").compareTo(afterFirstBid.currentPrice()));
    assertEquals(bidder1Id, afterFirstBid.currentWinnerId());
    assertEquals(1, afterFirstBid.totalBids());
    assertEquals(beforeExtend.plusSeconds(30), afterFirstBid.endTime());
    assertEquals(0, new BigDecimal("110").compareTo(afterFirstBid.minNextBid()));

    AtomicBoolean writing = new AtomicBoolean(true);
    AtomicReference<Throwable> failure = new AtomicReference<>();
    ExecutorService executor = Executors.newFixedThreadPool(5);
    CountDownLatch startLatch = new CountDownLatch(1);
    CountDownLatch doneLatch = new CountDownLatch(5);

    executor.submit(() -> {
      try {
        startLatch.await();
        for (int i = 1; i <= 100; i++) {
          String bidder = (i % 2 == 0) ? bidder1Id : bidder2Id;
          BigDecimal amount = new BigDecimal(100 + i * 10);
          auction.placeBid(bidder, amount);
          if (i % 10 == 0) {
            auction.extend(1);
          }
        }
      } catch (Throwable t) {
        failure.compareAndSet(null, t);
      } finally {
        writing.set(false);
        doneLatch.countDown();
      }
    });

    for (int r = 0; r < 4; r++) {
      executor.submit(() -> {
        try {
          startLatch.await();
          while (writing.get()) {
            Auction.Snapshot snap = auction.getSnapshot();
            assertTrue(snap.totalBids() >= 1);
            assertNotNull(snap.currentWinnerId());
            assertNotNull(snap.endTime());
            BigDecimal expectedMinNext = snap.currentPrice().add(new BigDecimal("10"));
            assertEquals(0, expectedMinNext.compareTo(snap.minNextBid()));
          }
        } catch (Throwable t) {
          failure.compareAndSet(null, t);
        } finally {
          doneLatch.countDown();
        }
      });
    }

    startLatch.countDown();
    assertTrue(doneLatch.await(10, TimeUnit.SECONDS));
    executor.shutdownNow();
    assertNull(failure.get());

    Auction.Snapshot finalSnap = auction.getSnapshot();
    assertEquals(101, finalSnap.totalBids());
    assertEquals(0, new BigDecimal("1100").compareTo(finalSnap.currentPrice()));
    assertEquals(0, new BigDecimal("1110").compareTo(finalSnap.minNextBid()));
    assertEquals(beforeExtend.plusSeconds(40), finalSnap.endTime());
  }
}
