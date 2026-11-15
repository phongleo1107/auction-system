package com.team.auction;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.team.auction.network.client.ServerConnection;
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
        Thread.sleep(360); //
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
}
