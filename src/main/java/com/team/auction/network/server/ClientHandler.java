package com.team.auction.network.server;

import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.observer.Observer;
import java.net.Socket;

/**
 * Mục đích: Quản lý và xử lý giao tiếp 2 chiều với một Client cụ thể trên một luồng riêng.
 * Lý do: Đảm bảo đa luồng phục vụ đồng thời nhiều Client mà không gây nghẽn Server.
 * Triển khai: Implements Runnable và Observer, đọc Request từ stream, gửi lại Response và nhận broadcast qua update().
 */
public class ClientHandler implements Runnable, Observer {

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính của ClientHandler:
  // - socket: Socket (Kết nối TCP tới Client)
  // - server: Server (Tham chiếu tới Server cha)
  // - out: ObjectOutputStream (Luồng gửi đối tượng tới Client)
  // - in: ObjectInputStream (Luồng nhận đối tượng từ Client)
  // - running: volatile boolean (Cờ kiểm soát vòng lặp xử lý Client)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo ClientHandler với socket kết nối và đối tượng Server cha.
   * Lý do: Lưu giữ thông tin socket để khởi tạo luồng I/O và liên kết với Server.
   * Triển khai: Gán socket và server vào thuộc tính thành viên.
   */
  public ClientHandler(Socket socket, Server server) {
    // TODO: Sinh viên tự gán socket và server
  }

  /**
   * Mục đích: Vòng đời chính của luồng xử lý kết nối client.
   * Lý do: Liên tục đọc các Request gửi từ Client cho đến khi ngắt kết nối.
   * Triển khai: Khởi tạo luồng ObjectOutputStream/ObjectInputStream, lặp đọc Request và gọi handleRequest.
   */
  @Override
  public void run() {
    // TODO: Sinh viên tự cài đặt:
    // 1. Mở ObjectOutputStream (nhớ flush()) và ObjectInputStream từ socket
    // 2. Vòng lặp while(running): đọc object, nếu là Request -> handleRequest() -> sendResponse()
    // 3. Trong khối finally: gọi close() để giải phóng tài nguyên
    throw new UnsupportedOperationException("TODO: Cài đặt run()");
  }

  /**
   * Mục đích: Điều phối xử lý nghiệp vụ theo loại Request từ client.
   * Lý do: Tách nhỏ các nhánh hành động (LOGIN, REGISTER, GET_AUCTIONS, PLACE_BID).
   * Triển khai: Dùng switch-case trên request.getAction() và gọi sang AuctionManager.
   */
  protected Response handleRequest(Request request) {
    // TODO: Sinh viên tự cài đặt điều phối xử lý:
    // Dựa vào request.getAction() để xử lý (ví dụ "PING", "LOGIN", "PLACE_BID"...)
    throw new UnsupportedOperationException("TODO: Cài đặt handleRequest()");
  }

  /**
   * Mục đích: Gửi một gói tin Response về cho Client qua Socket.
   * Lý do: Phản hồi kết quả xử lý cho Client ngay sau khi nhận Request.
   * Triển khai: Đồng bộ hóa ghi đối tượng response vào ObjectOutputStream và gọi flush().
   */
  public synchronized void sendResponse(Response response) {
    // TODO: Sinh viên tự cài đặt ghi response vào ObjectOutputStream và flush
    throw new UnsupportedOperationException("TODO: Cài đặt sendResponse()");
  }

  /**
   * Mục đích: Nhận thông báo sự kiện từ Subject (Observer pattern).
   * Lý do: Tiếp nhận sự kiện cập nhật giá realtime để broadcast ngay về cho Client.
   * Triển khai: Đóng gói sự kiện vào Response và gọi sendResponse().
   */
  @Override
  public void update(Object event) {
    // TODO: Sinh viên đóng gói event vào Response và gọi sendResponse(...)
    throw new UnsupportedOperationException("TODO: Cài đặt update()");
  }

  /**
   * Mục đích: Đóng socket và dọn dẹp tài nguyên luồng của client.
   * Lý do: Giải phóng bộ nhớ và thông báo cho Server xóa kết nối này.
   * Triển khai: Gán running = false, đóng in/out/socket và gọi server.removeClient(this).
   */
  public void close() {
    // TODO: Sinh viên gán running = false, đóng in, out, socket và gọi server.removeClient(this)
    throw new UnsupportedOperationException("TODO: Cài đặt close()");
  }
}
