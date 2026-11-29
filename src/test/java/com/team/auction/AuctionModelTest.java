package com.team.auction;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.InvalidBidException;
import com.team.auction.model.Auction;
import com.team.auction.model.AuctionStatus;
import com.team.auction.model.Bidder;
import com.team.auction.model.Item;
import com.team.auction.factory.ItemFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AuctionModelTest {

    private Auction auction;
    private Item item;
    private Bidder bidder1;
    private Bidder bidder2;

    @BeforeEach
    void setUp() {
        // LƯU Ý: Điều chỉnh lại constructor của Bidder và Auction nếu tham số trong repo của nhóm khác thứ tự
        item = new ItemFactory().createItem("ART", "ITEM-01", "Tranh Son Dau", "Mo ta", 100.0);
        bidder1 = new Bidder("BIDDER-01", "toan1", "123456");
        bidder2 = new Bidder("BIDDER-02", "toan2", "123456");
        auction = new Auction("AUC-01", item);
    }

    // Helper: lấy Bidder hiện tại dù getCurrentWinner() trả về Optional<Bidder> hay Bidder
    private Bidder unwrapWinner(Auction target) {
        Object winner = target.getCurrentWinner();
        if (winner instanceof java.util.Optional<?> opt) {
            return (Bidder) opt.orElse(null);
        }
        return (Bidder) winner;
    }

    // 1. Test đặt giá hợp lệ & tính nhất quán currentPrice, currentWinner, bidHistory
    @Test
    @DisplayName("Đặt giá hợp lệ phải cập nhật nhất quán giá, người thắng và lịch sử")
    void testPlaceBid_Valid_UpdatesStateConsistently() throws Exception {
        auction.start();

        auction.placeBid(bidder1, 150.0);
        assertEquals(150.0, auction.getCurrentPrice(), 0.001);
        assertEquals(bidder1, unwrapWinner(auction));
        assertEquals(1, auction.getBidHistory().size());

        auction.placeBid(bidder2, 220.0);
        assertEquals(220.0, auction.getCurrentPrice(), 0.001);
        assertEquals(bidder2, unwrapWinner(auction));
        assertEquals(2, auction.getBidHistory().size());
    }

    // 2. Test giá không hợp lệ
    @Test
    @DisplayName("Đặt giá <= giá hiện tại, giá âm, 0 hoặc NaN phải ném InvalidBidException")
    void testPlaceBid_InvalidAmount_ThrowsInvalidBidException() throws Exception {
        auction.start();
        auction.placeBid(bidder1, 150.0);

        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2, 150.0)); // Bằng giá hiện tại
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2, 120.0)); // Nhỏ hơn giá hiện tại
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2, 0.0));   // Bằng 0
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2, -50.0)); // Giá âm
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2, Double.NaN));
        assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder2, Double.POSITIVE_INFINITY));

        // Đảm bảo dữ liệu cũ không bị thay đổi sau các lượt đặt giá lỗi
        assertEquals(150.0, auction.getCurrentPrice(), 0.001);
        assertEquals(bidder1, unwrapWinner(auction));
        assertEquals(1, auction.getBidHistory().size());
        assertThrows(UnsupportedOperationException.class, () -> auction.getBidHistory().clear());
    }

    // 3. Test phiên đã đóng / chưa chạy (OPEN, FINISHED, PAID, CANCELED)
    @Test
    @DisplayName("Phiên không ở trạng thái RUNNING phải ném AuctionClosedException")
    void testPlaceBid_NotRunning_ThrowsAuctionClosedException() throws Exception {
        // Trạng thái OPEN
        assertThrows(AuctionClosedException.class, () -> auction.placeBid(bidder1, 150.0));

        // Trạng thái FINISHED
        auction.start();
        auction.placeBid(bidder1, 150.0);
        auction.finish();
        assertThrows(AuctionClosedException.class, () -> auction.placeBid(bidder2, 200.0));

        // Trạng thái PAID
        auction.markAsPaid();
        assertThrows(AuctionClosedException.class, () -> auction.placeBid(bidder2, 250.0));

        // Trạng thái CANCELED
        Auction canceledAuction = new Auction("AUC-02", item);
        canceledAuction.cancel();
        assertThrows(AuctionClosedException.class, () -> canceledAuction.placeBid(bidder1, 150.0));
    }

    // 4. Test bidder không hợp lệ
    @Test
    @DisplayName("Bidder null hoặc thiếu ID phải ném InvalidBidException")
    void testPlaceBid_InvalidBidder_ThrowsInvalidBidException() {
        auction.start();

        Bidder nullIdBidder = new Bidder(null, "no_id", "123");
        Bidder blankIdBidder = new Bidder("   ", "blank_id", "123");

        assertThrows(InvalidBidException.class, () -> auction.placeBid(null, 150.0));
        assertThrows(InvalidBidException.class, () -> auction.placeBid(nullIdBidder, 150.0));
        assertThrows(InvalidBidException.class, () -> auction.placeBid(blankIdBidder, 150.0));
        assertTrue(auction.getBidHistory().isEmpty());
    }

    // 5. Test luồng chuyển trạng thái hợp lệ và bất hợp lệ
    @Test
    @DisplayName("Chặn các bước chuyển trạng thái sai vòng đời AuctionStatus")
    void testStatusTransitions_Invalid_ThrowsIllegalStateException() throws Exception {
        // OPEN không được nhảy thẳng sang FINISHED hoặc PAID
        assertThrows(IllegalStateException.class, () -> auction.setStatus(AuctionStatus.FINISHED));
        assertThrows(IllegalStateException.class, () -> auction.setStatus(AuctionStatus.PAID));

        // FINISHED không có người thắng không được sang PAID
        auction.start();
        auction.finish();
        assertThrows(IllegalStateException.class, () -> auction.markAsPaid());

        // FINISHED không được quay ngược về RUNNING hoặc OPEN
        assertThrows(IllegalStateException.class, () -> auction.setStatus(AuctionStatus.RUNNING));
        assertThrows(IllegalStateException.class, () -> auction.setStatus(AuctionStatus.OPEN));

        // CANCELED là trạng thái cuối, không thể mở lại
        Auction canceledAuction = new Auction("AUC-03", item);
        canceledAuction.cancel();
        assertThrows(IllegalStateException.class, () -> canceledAuction.start());
    }

    // 6. Test đa luồng kiểm chứng synchronized trên placeBid()
    @Test
    @DisplayName("Nhiều luồng đặt giá đồng thời vẫn giữ đúng người thắng có giá cao nhất")
    void testPlaceBid_ConcurrentThreads_PreservesInvariant() throws InterruptedException {
        auction.start();
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);

        List<Bidder> bidders = new ArrayList<>();
        for (int i = 1; i <= threadCount; i++) {
            final int index = i;
            final double bidAmount = 100.0 + index * 10.0; // Cao nhất là 300.0 (index = 20)
            Bidder b = new Bidder("B-" + index, "user" + index, "pass");
            bidders.add(b);

            executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    auction.placeBid(b, bidAmount);
                } catch (Exception ignored) {
                    // Các luồng đến sau nhưng giá thấp hơn bị ném InvalidBidException là đúng kỳ vọng
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        readyLatch.await();
        startLatch.countDown(); // Thả tất cả 20 luồng chạy cùng lúc
        assertTrue(doneLatch.await(5, TimeUnit.SECONDS));
        executor.shutdown();

        // Dù thứ tự luồng chạy thế nào, giá cuối cùng bắt buộc phải là 300.0 và thuộc về B-20
        assertEquals(300.0, auction.getCurrentPrice(), 0.001);
        assertEquals(bidders.get(threadCount - 1), unwrapWinner(auction));
        assertFalse(auction.getBidHistory().isEmpty());
    }
}