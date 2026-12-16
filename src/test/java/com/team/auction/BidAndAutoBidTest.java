package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.enums.BidStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho BidTransaction và AutoBid.
 * Lý do: Đảm bảo bất biến đầu vào (mã phiên, mã người đặt, số tiền dương) và cập nhật trạng thái đúng.
 * Triển khai: Kiểm tra khởi tạo hợp lệ, đổi trạng thái, cập nhật maxAmount và chặn tham số sai.
 */
class BidAndAutoBidTest {

  /** Kiểm tra BidTransaction khởi tạo hợp lệ, cập nhật trạng thái và chặn tham số không hợp lệ. */
  @Test
  @DisplayName("BidTransaction lưu đúng thông tin, đổi trạng thái và chặn đầu vào sai")
  void testBidTransactionValidationAndStatus() {
    BidTransaction tx = new BidTransaction(" auc-1 ", " bidder-1 ", new BigDecimal("500000"));
    assertNotNull(tx.getId());
    assertNotNull(tx.getBidTime());
    assertEquals("auc-1", tx.getAuctionId());
    assertEquals("bidder-1", tx.getBidderId());
    assertEquals(0, new BigDecimal("500000").compareTo(tx.getAmount()));
    assertEquals(BidStatus.VALID, tx.getStatus());

    tx.setStatus(BidStatus.REJECTED);
    assertEquals(BidStatus.REJECTED, tx.getStatus());

    assertThrows(IllegalArgumentException.class, () -> tx.setStatus(null));
    assertThrows(IllegalArgumentException.class,
        () -> new BidTransaction(null, "b1", BigDecimal.TEN));
    assertThrows(IllegalArgumentException.class,
        () -> new BidTransaction("a1", "  ", BigDecimal.TEN));
    assertThrows(IllegalArgumentException.class,
        () -> new BidTransaction("a1", "b1", BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class,
        () -> new BidTransaction("a1", "b1", new BigDecimal("-1")));
  }

  /** Kiểm tra AutoBid khởi tạo hợp lệ, hỗ trợ trường step, rehydrate và chặn tham số không hợp lệ. */
  @Test
  @DisplayName("AutoBid khởi tạo active, hỗ trợ bước nhảy step, rehydrate và chặn đầu vào sai")
  void testAutoBidValidationAndState() {
    AutoBid autoBid = new AutoBid(" auc-2 ", " bidder-2 ", new BigDecimal("2000000"));
    assertEquals("auc-2", autoBid.getAuctionId());
    assertEquals("bidder-2", autoBid.getBidderId());
    assertEquals(0, new BigDecimal("2000000").compareTo(autoBid.getMaxAmount()));
    assertNull(autoBid.getStep());
    assertTrue(autoBid.isActive());

    autoBid.setMaxAmount(new BigDecimal("3000000"));
    assertEquals(0, new BigDecimal("3000000").compareTo(autoBid.getMaxAmount()));

    autoBid.setStep(new BigDecimal("50000"));
    assertEquals(0, new BigDecimal("50000").compareTo(autoBid.getStep()));
    autoBid.setStep(null);
    assertNull(autoBid.getStep());

    autoBid.setActive(false);
    assertFalse(autoBid.isActive());

    LocalDateTime created = LocalDateTime.of(2026, 12, 15, 9, 30);
    AutoBid stepped = AutoBid.rehydrate(
        "ab-99", "auc-3", "bidder-3", new BigDecimal("5000000"),
        new BigDecimal("100000"), true, created);
    assertEquals("ab-99", stepped.getId());
    assertEquals(0, new BigDecimal("100000").compareTo(stepped.getStep()));
    assertEquals(created, stepped.getCreatedAt());

    assertThrows(IllegalArgumentException.class, () -> autoBid.setMaxAmount(null));
    assertThrows(IllegalArgumentException.class, () -> autoBid.setMaxAmount(BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> autoBid.setStep(BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> autoBid.setStep(new BigDecimal("-10")));
    assertThrows(IllegalArgumentException.class,
        () -> new AutoBid("a2", "b2", BigDecimal.TEN, BigDecimal.ZERO));
    assertThrows(IllegalArgumentException.class, () -> new AutoBid(" ", "b2", BigDecimal.TEN));
    assertThrows(IllegalArgumentException.class, () -> new AutoBid("a2", null, BigDecimal.TEN));
    assertThrows(IllegalArgumentException.class,
        () -> new AutoBid("a2", "b2", new BigDecimal("-100")));
  }
}
