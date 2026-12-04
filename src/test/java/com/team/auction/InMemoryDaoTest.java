package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.persistence.dao.AuctionDao;
import com.team.auction.persistence.dao.AutoBidDao;
import com.team.auction.persistence.dao.BidTransactionDao;
import com.team.auction.persistence.dao.InMemoryAuctionDao;
import com.team.auction.persistence.dao.InMemoryAutoBidDao;
import com.team.auction.persistence.dao.InMemoryBidTransactionDao;
import com.team.auction.persistence.dao.InMemoryItemDao;
import com.team.auction.persistence.dao.InMemoryUserDao;
import com.team.auction.persistence.dao.ItemDao;
import com.team.auction.persistence.dao.UserDao;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho cả 5 lớp InMemory*Dao dùng ConcurrentHashMap.
 * Lý do: Xác nhận lưu trữ, tìm kiếm, bản sao bất biến, upsert AutoBid và an toàn đa luồng.
 * Triển khai: Test riêng từng DAO kèm bài test ghi đồng thời bằng ExecutorService.
 */
class InMemoryDaoTest {

  /** Kiểm tra InMemoryUserDao lưu, tìm theo id/username/email không phân biệt hoa thường và đếm chính xác. */
  @Test
  @DisplayName("InMemoryUserDao: save, findById, findByUsername/Email (case-insensitive) và guard null")
  void testInMemoryUserDao() {
    UserDao dao = new InMemoryUserDao();
    User alice = new User("Alice", "h1", "s1", "Alice@Auction.Local", "Alice", Role.NORMAL);
    dao.save(alice);

    assertEquals(1, dao.count());
    assertTrue(dao.findById(alice.getId()).isPresent());
    assertTrue(dao.findByUsername("  alice ").isPresent());
    assertTrue(dao.findByEmail("alice@auction.local").isPresent());
    assertTrue(dao.findByUsername(" ").isEmpty());
    assertTrue(dao.findById(null).isEmpty());
    assertThrows(NullPointerException.class, () -> dao.save(null));
    assertThrows(UnsupportedOperationException.class, () -> dao.findAll().clear());
  }

  /** Kiểm tra InMemoryItemDao lưu sản phẩm và lọc đúng theo sellerId. */
  @Test
  @DisplayName("InMemoryItemDao: save, findById và findBySellerId trả danh sách bất biến")
  void testInMemoryItemDao() {
    ItemDao dao = new InMemoryItemDao();
    Item item1 = new Art("Tranh 1", "Mo ta", "seller-1", new BigDecimal("100"),
        ItemCondition.NEW, "A", 2024, "Son dau");
    Item item2 = new Art("Tranh 2", "Mo ta", "seller-2", new BigDecimal("200"),
        ItemCondition.USED, "B", 2023, "Son dau");
    dao.save(item1);
    dao.save(item2);

    assertEquals(2, dao.count());
    List<Item> seller1Items = dao.findBySellerId("seller-1");
    assertEquals(1, seller1Items.size());
    assertEquals(item1.getId(), seller1Items.get(0).getId());
    assertTrue(dao.findBySellerId(" ").isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> seller1Items.clear());
  }

  /** Kiểm tra InMemoryAuctionDao lưu phiên đấu giá và lọc đúng theo sellerId. */
  @Test
  @DisplayName("InMemoryAuctionDao: save, findById và findBySellerId")
  void testInMemoryAuctionDao() {
    AuctionDao dao = new InMemoryAuctionDao();
    LocalDateTime now = LocalDateTime.now();
    Auction a1 = new Auction("item-1", "seller-1", new BigDecimal("100"),
        new BigDecimal("10"), now, now.plusMinutes(30));
    Auction a2 = new Auction("item-2", "seller-2", new BigDecimal("200"),
        new BigDecimal("20"), now, now.plusMinutes(30));
    dao.save(a1);
    dao.save(a2);

    assertEquals(2, dao.count());
    assertTrue(dao.findById(a1.getId()).isPresent());
    assertEquals(1, dao.findBySellerId("seller-1").size());
    assertTrue(dao.findBySellerId(null).isEmpty());
  }

  /** Kiểm tra InMemoryBidTransactionDao ghi đồng thời từ nhiều luồng không mất bản ghi. */
  @Test
  @DisplayName("InMemoryBidTransactionDao: lưu đồng thời nhiều luồng và trả danh sách bất biến")
  void testInMemoryBidTransactionDaoConcurrent() throws InterruptedException {
    BidTransactionDao dao = new InMemoryBidTransactionDao();
    int threads = 16;
    ExecutorService executor = Executors.newFixedThreadPool(threads);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(threads);

    for (int i = 1; i <= threads; i++) {
      final int idx = i;
      executor.submit(() -> {
        try {
          start.await();
          dao.save(new BidTransaction("auc-1", "bidder-" + idx, BigDecimal.valueOf(idx * 10L)));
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

    List<BidTransaction> history = dao.findByAuctionId("auc-1");
    assertEquals(threads, history.size());
    assertTrue(dao.findByAuctionId("unknown").isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> history.clear());
  }

  /** Kiểm tra InMemoryAutoBidDao upsert không trùng lặp theo bidderId và deactivate chính xác. */
  @Test
  @DisplayName("InMemoryAutoBidDao: upsert theo (auctionId, bidderId) và deactivate")
  void testInMemoryAutoBidDaoUpsertAndDeactivate() {
    AutoBidDao dao = new InMemoryAutoBidDao();
    dao.save(new AutoBid("auc-1", "b1", new BigDecimal("500")));
    dao.save(new AutoBid("auc-1", "b1", new BigDecimal("800")));
    dao.save(new AutoBid("auc-1", "b2", new BigDecimal("900")));

    List<AutoBid> active = dao.findActiveByAuctionId("auc-1");
    assertEquals(2, active.size());
    AutoBid b1Auto = active.stream()
        .filter(ab -> "b1".equals(ab.getBidderId()))
        .findFirst()
        .orElseThrow();
    assertEquals(0, new BigDecimal("800").compareTo(b1Auto.getMaxAmount()));

    dao.deactivate("auc-1", "b1");
    List<AutoBid> afterDeactivate = dao.findActiveByAuctionId("auc-1");
    assertEquals(1, afterDeactivate.size());
    assertEquals("b2", afterDeactivate.get(0).getBidderId());

    dao.save(new AutoBid("auc-2", "b1", new BigDecimal("700")));
    dao.deactivateAllByBidder("b1");
    assertTrue(dao.findActiveByAuctionId("auc-2").isEmpty());
    assertEquals("b2", dao.findActiveByAuctionId("auc-1").get(0).getBidderId());
  }
}
