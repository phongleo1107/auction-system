package com.team.auction;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.team.auction.factory.ItemFactory;
import com.team.auction.model.Auction;
import com.team.auction.model.AuctionStatus;
import com.team.auction.model.Bidder;
import com.team.auction.model.Item;
import com.team.auction.model.Seller;
import com.team.auction.network.client.ServerConnection;
import com.team.auction.network.protocol.PlaceBidPayload;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.network.server.Server;
import com.team.auction.service.AuctionManager;



/**
 * Mục đích: Kiểm thử tầng mạng qua Socket thật — PING, nghiệp vụ LOGIN/GET_AUCTIONS,
 * payload sai, đóng socket đúng cách và Observer broadcast realtime.
 * Lý do: Xác nhận phần việc "Server & Network" hoạt động end-to-end.
 * Triển khai: Khởi động Server trên luồng riêng, dùng ServerConnection thật để gửi Request.
 */

public class NetworkTest {
    private static final int TEST_PORT = 18367;
    private Server server;
    private Thread serverThread;

    /**
   * Mục đích: Khởi động server và reset AuctionManager trước mỗi test.
   * Lý do: Đảm bảo mỗi test chạy trong môi trường sạch, server đang lắng nghe.
   * Triển khai: Chạy server.start() trên daemon thread riêng và chờ port sẵn sàng.
   */

    @BeforeEach 
    void setUp() throws Exception {
        AuctionManager.getInstance().reset(); // Reset trạng thái đấu giá
        server = new Server();
        serverThread = new Thread(() -> {
            try {
                server.start(TEST_PORT);
            } catch (Exception e) {
                e.printStackTrace();
                // server đã bị dừng hoặc lỗi, in ra để debug
            }
        });
        serverThread.setDaemon(true); // Đặt luồng server là daemon để tự động dừng khi JVM kết thúc
        serverThread.start(); // Chờ một khoảng thời gian ngắn để server kịp khởi động và lắng nghe trên port
        Thread.sleep(670); // Chờ 670ms để server khởi động xong (có thể điều chỉnh nếu cần)
    }

    /**
   * Mục đích: Dừng server và dọn dẹp sau mỗi test.
   * Lý do: Giải phóng port để các test tiếp theo không bị conflict.
   * Triển khai: Gọi server.stop() và chờ luồng server kết thúc.
   */

    @AfterEach 
    void tearDown() throws Exception {
        server.stop();
        serverThread.join(1000); // Chờ luồng server kết thúc
    }

    // ==========================================================================
    // 1. Kiểm thử PING qua Socket thật
    // ==========================================================================
    /**
    * Mục đích: Xác nhận server phản hồi PONG khi nhận PING qua TCP Socket.
    * Lý do: Kiểm tra kênh truyền ObjectStream hoạt động cơ bản hai chiều.
    * Triển khai: Mở ServerConnection, gửi Request("PING", null), kiểm tra Response.
    */

    @Test 
    void testPingViaTcpSocket() throws Exception {
        ServerConnection connection = new ServerConnection();                                   // Tạo kết nối TCP tới server
        connection.connect("localhost", TEST_PORT);                                       // Kết nối tới server đang lắng nghe trên TEST_PORT
        Response response = connection.sendRequest(new Request("PING", null));  // Gửi PING
        assertTrue(response.isSuccess());                                                       // Kiểm tra phản hồi thành công
        assertEquals("PONG", response.getMessage());                                            // Kiểm tra thông điệp phản hồi là PONG
        connection.disconnect();                                                                // Ngắt kết nối
    }

    // ==========================================================================
    // 2. Kiểm thử action nghiệp vụ: LOGIN và GET_AUCTIONS qua Socket thật
    // ==========================================================================

    /**
    * Mục đích: Xác nhận LOGIN thành công trả về User và LOGIN sai trả về failure.
    * Lý do: Kiểm tra luồng xử lý nghiệp vụ đăng nhập qua kênh socket thật.
    * Triển khai: Đăng ký user trong AuctionManager, gửi Request LOGIN đúng/sai.
    */

    @Test 
    void testLoginActionViaTcpSocket() throws Exception { // Kiểm thử Login qua Tcp Socket
        // Chuẩn bị dữ liệu
        Bidder bidder = new Bidder("b1", "abc123", "pass123", "Do Mixi");
        AuctionManager.getInstance().registerUser(bidder); // Đăng ký user để test login thành công

        ServerConnection connection = new ServerConnection(); // Tạo kết nối TCP tới server
        connection.connect("localhost", TEST_PORT); // Kết nối tới server đang lắng nghe trên TEST_PORT

        // Login thành công (đúng thông tin)
        Object[] correctCredentials = new Object[]{"abc123", "pass123"};
        Response successResponse = connection.sendRequest(new Request("LOGIN", correctCredentials));
        assertTrue(successResponse.isSuccess(), "Login đúng thông tin - thành công");  // Kiểm tra phản hồi thành công
        assertNotNull(successResponse.getData(), "Login thành công - trả về đối tượng User"); 

        // Login thất bại (sai thông tin)
        Object[] wrongCredentials = new Object[]{"abc123", "wrongpass"};
        Response failureResponse = connection.sendRequest(new Request("LOGIN", wrongCredentials));
        assertFalse(failureResponse.isSuccess(), "Login sai thông tin - thất bại");  // Kiểm tra phản hồi thất bại

        connection.disconnect(); // Ngắt kết nối
    }

    /**
 * Mục đích: Xác nhận GET_AUCTIONS trả về danh sách phiên đấu giá hiện có.
 * Lý do: Kiểm tra luồng lấy dữ liệu từ AuctionManager qua kênh socket thật.
 * Triển khai: Tạo auction trong manager, gửi GET_AUCTIONS và kiểm tra list trả về.
 */
@Test
void testGetAuctionsActionViaTcpSocket() throws Exception { // Kiểm thử lấy hành động đấu giá qua Tcp Socket
    // Chuẩn bị dữ liệu
    Seller seller = new Seller("s1", "seller1", "pass", "Nguoi Ban");
    AuctionManager.getInstance().registerUser(seller); // Đăng ký seller để tạo auction
    Item item = new ItemFactory().createItem("ELECTRONICS", "i1", "Laptop", "Core i5", 10000000.0); // Tạo item để đấu giá
    Auction auction = new Auction("auc-net-01", item, seller, LocalDateTime.now().plusDays(1)); // Tạo auction với thời gian kết thúc 1 ngày sau
    auction.setStatus(AuctionStatus.RUNNING); // Đặt trạng thái auction là RUNNING để có thể tham gia đấu giá
    AuctionManager.getInstance().createAuction(auction); // Thêm auction vào AuctionManager

    ServerConnection connection = new ServerConnection();
    connection.connect("localhost", TEST_PORT); // Kết nối tới server đang lắng nghe trên TEST_PORT

    Response response = connection.sendRequest(new Request("GET_AUCTIONS", null)); // Gửi GET_AUCTIONS request

    assertTrue(response.isSuccess(), "GET_AUCTIONS phải thành công");
    assertNotNull(response.getData(), "Phải trả về dữ liệu");

    @SuppressWarnings("unchecked") 
    List<Auction> auctions = (List<Auction>) response.getData();
    assertFalse(auctions.isEmpty(), "Danh sách không được rỗng");
    assertEquals("auc-net-01", auctions.get(0).getId());

    connection.disconnect();
}

    // ==========================================================================
    // 3. Kiểm tra payload sai và đóng socket đúng cách
    // ==========================================================================
    /**
    * Mục đích: Xác nhận server trả về failure khi nhận action không hợp lệ.
    * Lý do: Server phải xử lý gracefully với action không tồn tại thay vì crash.
    * Triển khai: Gửi action "UNKNOWN_ACTION" và kiểm tra response.isSuccess() == false.
    */

    @Test
    void testUnknownActionReturnsFailure() throws Exception { // Kiểm thử action sai có trả về sai không
        ServerConnection connection = new ServerConnection();
        connection.connect("localhost", TEST_PORT); // Kết nối tới server đang lắng nghe trên TEST_PORT

        Response response = connection.sendRequest(new Request("UNKNOWN_ACTION", null));
        
        assertNotNull(response, "Server phải luôn trả về Response dù action không hợp lệ");
        assertFalse(response.isSuccess(), "Action không hợp lệ phải trả về failure");

        connection.disconnect();
    }

    /**
    * Mục đích: Xác nhận server không crash khi client gửi payload sai kiểu cho LOGIN.
    * Lý do: Payload không phải Object[] phải được bắt lỗi và trả về response lỗi.
    * Triển khai: Gửi LOGIN với payload là String thay vì Object[], kiểm tra response failure.
    */

    @Test
    void testLoginWithMalformedPayloadReturnsFailure() throws Exception {   // Kiểm thử payload login sai kiểu có trả về sai không
        ServerConnection connection = new ServerConnection();
        connection.connect("localhost", TEST_PORT);
        // Payload sai kiểu: String thay vì Object[]

        Response response = connection.sendRequest(new Request("LOGIN", "malformed-payload"));

        assertNotNull(response, "Server phải trả về Response ngay cả khi payload sai");
        assertFalse(response.isSuccess(), "Payload sai phải trả về failure");

        connection.disconnect();
    }

    /**
    * Mục đích: Xác nhận socket được đóng đúng cách — isConnected() trả về false sau disconnect.
    * Lý do: Giải phóng tài nguyên mạng là bắt buộc khi thoát ứng dụng.
    * Triển khai: Kết nối, gửi PING thành công, disconnect rồi kiểm tra trạng thái.
    */

    @Test
    void testSocketClosedProperlyAfterDisconnect() throws Exception { // Kiểm thử Socket có đóng đúng cách sau khi ngắt kết nối không
        ServerConnection conn = new ServerConnection();
        conn.connect("localhost", TEST_PORT);
        assertTrue(conn.isConnected(), "Phải kết nối được");

        conn.sendRequest(new Request("PING", null));
        conn.disconnect();

        assertFalse(conn.isConnected(), "isConnected() phải là false sau khi disconnect");
    }

    // ==========================================================================
    // 4. Observer broadcast realtime sau khi request-response cơ bản ổn định
    // ==========================================================================
    /**
    * Mục đích: Xác nhận Server broadcast sự kiện đến tất cả Observer đã đăng ký.
    * Lý do: Cơ chế realtime cho phép client nhận giá mới ngay khi có người đặt giá.
    * Triển khai: Đăng ký Observer thủ công, gọi server.notifyObservers() và kiểm tra update().
    */

    @Test
    void testBroadcastReachesAllObservers() throws InterruptedException { // Kiểm thử Broadcast có tới được tất cả Observers hay không
        List<Object> received = new ArrayList<>();          // Danh sách nhận sự kiện từ Observer
        CountDownLatch latch = new CountDownLatch(2);       // Chờ 2 Observer nhận sự kiện
        server.addObserver(e -> {
            received.add(e); latch.countDown(); 
        });
        server.addObserver(e -> {
            received.add(e); latch.countDown(); 
        });                                                 // Thêm 2 Observer để nhận broadcast

        server.notifyObservers("BID_UPDATE:auc-01:5000000");   // Gửi sự kiện broadcast đến tất cả Observer

        assertTrue(latch.await(2, TimeUnit.SECONDS));                 // Chờ tối đa 2 giây để tất cả Observer nhận sự kiện
        assertEquals(2, received.size());                   // Kiểm tra cả 2 Observer đều nhận được sự kiện
    }

    // ==========================================================================
    // 5. Kiểm thử nhiều Client cùng đặt giá đồng thời
    // ==========================================================================
    /**
     * Mục đích: Xác nhận nhiều Client đặt giá gần như đồng thời không làm hỏng dữ liệu.
     * Lý do: Kiểm tra tính thread-safe của AuctionManager.placeBid() và Server đa luồng.
     * Triển khai: 3 Bidder kết nối riêng, dùng CountDownLatch xuất phát đồng thời.
     */

    
    @Test
    void testMultipleClientsBidConcurrently() throws Exception { // Kiểm thử chạy nhiều luồng một lúc
        // --- Chuẩn bị dữ liệu ---
        Seller seller = new Seller("s-con", "seller_con", "pass", "Nguoi Ban");
        AuctionManager.getInstance().registerUser(seller);
        Item item = new ItemFactory().createItem("ELECTRONICS", "i-con", "Laptop", "Core i7", 1_000_000.0);
        Auction auction = new Auction("auc-con-01", item, seller, LocalDateTime.now().plusDays(1));
        auction.setStatus(AuctionStatus.RUNNING);
        AuctionManager.getInstance().createAuction(auction);

        // Đăng ký 3 Bidder
        double[] amounts = {3_000_000.0, 5_000_000.0, 4_000_000.0};
        for (int i = 1; i <= 3; i++) {
            AuctionManager.getInstance().registerUser(
                new Bidder("bid-c" + i, "bidder_c" + i, "pass", "Bidder " + i));
        }

        // --- Chạy 3 luồng đặt giá đồng thời ---
        int N = 3;
        CountDownLatch startGun  = new CountDownLatch(1);  // hiệu lệnh xuất phát
        CountDownLatch doneLatch  = new CountDownLatch(N);  // chờ tất cả xong
        List<Response> responses  = java.util.Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < N; i++) {
            final int idx = i;
            new Thread(() -> {
                try {
                    ServerConnection conn = new ServerConnection();
                    conn.connect("localhost", TEST_PORT);
                    startGun.await(); // chờ hiệu lệnh xuất phát đồng thời
                    Response r = conn.sendRequest(new Request("PLACE_BID",
                        new PlaceBidPayload("auc-con-01", "bidder_c" + (idx + 1), amounts[idx])));
                    responses.add(r);
                    conn.disconnect();
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            }).start();
        }
        startGun.countDown();                           // xuất phát
        assertTrue(doneLatch.await(10, TimeUnit.SECONDS), "Các luồng phải hoàn thành trong 10s");
        // --- Kiểm tra kết quả ---
        Auction result = AuctionManager.getInstance().getAuction("auc-con-01").orElseThrow();
        // Giá cao nhất phải thắng
        assertEquals(5_000_000.0, result.getCurrentPrice(), "Giá cao nhất phải là 5 triệu");
        assertNotNull(result.getCurrentWinner(), "Phải có người thắng");
        assertEquals("bidder_c2", result.getCurrentWinner().getUsername(), "Bidder 2 phải thắng");
    }

    @Test
    void testMalformedPlaceBidPayloadDoesNotCloseConnection() throws Exception { // Kiểm thử Payload sai dạng nhưng không trả về lỗi
        ServerConnection connection = new ServerConnection();
        connection.connect("localhost", TEST_PORT);
        // Gửi payload sai cho PLACE_BID

        try {
            //-- Chuẩn bị dữ liệu --
            Object[] malformedPayloads = {
                null,
                "not an array",
                new Object[0],
                new Object[]{"auction_id"},
                new Object[]{"auction_id", "bidder", "not a number"},
                new PlaceBidPayload(null, "bidder", 100.0),
                new PlaceBidPayload("auction_id", " ", 100.0),
                new PlaceBidPayload("auction_id", "bidder", Double.NaN),
                new PlaceBidPayload("auction_id", "bidder", Double.POSITIVE_INFINITY)
            };
        
            for (Object payload : malformedPayloads) {
                Response response = connection.sendRequest(new Request("PLACE_BID", payload));
                assertNotNull(response); //Server phải trả về Response ngay cả khi payload sai
                assertFalse(response.isSuccess()); //Payload sai phải trả về failure
            }

            Response ping = connection.sendRequest(new Request("PING", null)); // Gửi ping để xác nhận handler vẫn trả lời
            assertTrue(ping.isSuccess());
            assertEquals("PONG", ping.getMessage());

        } finally {
            connection.disconnect();
        }    
    }


    
    @Test // Test kết nối nhiều Client, đặt giá gần như đồng thời
    void testBroadcastReachesClientViaSocket() throws Exception {
        AuctionManager manager = AuctionManager.getInstance();

        // Chuẩn bị dữ liệu

        Seller seller = new Seller(
                "seller-broadcast", "seller_broadcast", "pass", "Seller");
        Bidder bidder = new Bidder(
                "bidder-broadcast", "bidder_broadcast", "pass", "Bidder");

        manager.registerUser(seller);
        manager.registerUser(bidder);

        Item item = new ItemFactory().createItem(
                "ELECTRONICS",
                "item-broadcast",
                "Laptop",
                "Core i7",
                1_000_000.0);

        Auction auction = new Auction(
                "auction-broadcast",
                item,
                seller,
                LocalDateTime.now().plusDays(1));

        auction.setStatus(AuctionStatus.RUNNING);
        manager.createAuction(auction);

        ServerConnection first = new ServerConnection();
        ServerConnection second = new ServerConnection();

        CountDownLatch broadcasts = new CountDownLatch(2);
        AtomicReference<Response> firstBroadcast = new AtomicReference<>();
        AtomicReference<Response> secondBroadcast = new AtomicReference<>();

        try {
            first.connect("localhost", TEST_PORT);
            second.connect("localhost", TEST_PORT);

            first.setBroadcastHandler(response -> {
                firstBroadcast.set(response);
                broadcasts.countDown();
            });

            second.setBroadcastHandler(response -> {
                secondBroadcast.set(response);
                broadcasts.countDown();
            });

            Response bidResponse = first.sendRequest(new Request(
                    "PLACE_BID",
                    new PlaceBidPayload(
                            "auction-broadcast",
                            "bidder_broadcast",
                            1_500_000.0
            )));

            assertTrue(bidResponse.isSuccess(), bidResponse.getMessage());

            assertTrue(
                    broadcasts.await(3, TimeUnit.SECONDS),
                    "Cả hai client phải nhận broadcast");

            assertBroadcastHasNewPrice(firstBroadcast.get());
            assertBroadcastHasNewPrice(secondBroadcast.get());
        } finally {
            first.disconnect();
            second.disconnect();
        }
    }

    private void assertBroadcastHasNewPrice(Response response) {
        assertNotNull(response);
        assertEquals("BROADCAST_UPDATE", response.getMessage());

        Auction updatedAuction = (Auction) response.getData();
        assertEquals("auction-broadcast", updatedAuction.getId());
        assertEquals(1_500_000.0, updatedAuction.getCurrentPrice());
    }

    @Test 
    void testInputFilterRejectsUnapprovedClass() throws Exception { // Kiểm thử filter có từ chối class không hợp lệ không
        ServerConnection connection = new ServerConnection();
        connection.connect("localhost", TEST_PORT);

        try {
            assertThrows(IOException.class, () -> connection.sendRequest(new Request("PLACE_BID", new java.util.Date())));
        } finally {
            connection.disconnect();
        }

    }
}
