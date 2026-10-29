package com.team.auction.network.server;

import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.observer.Observer;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Mục đích: Quản lý và xử lý giao tiếp 2 chiều với một Client cụ thể trên một luồng riêng.
 * Lý do: Đảm bảo đa luồng phục vụ đồng thời nhiều Client mà không gây nghẽn Server.
 * Triển khai: Implements Runnable và Observer, đọc Request từ stream, gửi lại Response và nhận broadcast qua update().
 */
public class ClientHandler implements Runnable, Observer {
  private final Socket socket;
  private final Server server;
  private ObjectOutputStream out;
  private ObjectInputStream in;
  private volatile boolean running = true;

  /**
   * Mục đích: Khởi tạo ClientHandler với socket kết nối và đối tượng Server cha.
   * Lý do: Lưu giữ thông tin socket để khởi tạo luồng I/O và liên kết với Server.
   * Triển khai: Gán socket và server vào thuộc tính thành viên.
   */
  public ClientHandler(Socket socket, Server server) {
    this.socket = socket;
    this.server = server;
  }

  /**
   * Mục đích: Vòng đời chính của luồng xử lý kết nối client.
   * Lý do: Liên tục đọc các Request gửi từ Client cho đến khi ngắt kết nối.
   * Triển khai: Khởi tạo luồng ObjectOutputStream/ObjectInputStream, lặp đọc Request và gọi handleRequest.
   */
  @Override
  public void run() {
    try {
      out = new ObjectOutputStream(socket.getOutputStream());
      out.flush();
      in = new ObjectInputStream(socket.getInputStream());

      while (running) {
        Object obj = in.readObject();
        if (obj instanceof Request request) {
          Response response = handleRequest(request);
          sendResponse(response);
        }
      }
    } catch (IOException | ClassNotFoundException e) {
      // Client ngắt kết nối
    } finally {
      close();
    }
  }

  /**
   * Mục đích: Điều phối xử lý nghiệp vụ theo loại Request từ client.
   * Lý do: Tách nhỏ các nhánh hành động (LOGIN, REGISTER, GET_AUCTIONS, PLACE_BID).
   * Triển khai: Dùng switch-case trên request.getAction() và gọi sang AuctionManager.
   */
  protected Response handleRequest(Request request) {
    if (request == null || request.getAction() == null) {
      return new Response(false, "Yêu cầu không hợp lệ");
    }
    // Khung điều phối xử lý theo action
    return switch (request.getAction()) {
      case "PING" -> new Response(true, "PONG");
      default -> new Response(true, "Đã nhận lệnh: " + request.getAction());
    };
  }

  /**
   * Mục đích: Gửi một gói tin Response về cho Client qua Socket.
   * Lý do: Phản hồi kết quả xử lý cho Client ngay sau khi nhận Request.
   * Triển khai: Đồng bộ hóa ghi đối tượng response vào ObjectOutputStream và gọi flush().
   */
  public synchronized void sendResponse(Response response) {
    try {
      if (out != null) {
        out.writeObject(response);
        out.flush();
      }
    } catch (IOException e) {
      close();
    }
  }

  /**
   * Mục đích: Nhận thông báo sự kiện từ Subject (Observer pattern).
   * Lý do: Tiếp nhận sự kiện cập nhật giá realtime để broadcast ngay về cho Client.
   * Triển khai: Đóng gói sự kiện vào Response và gọi sendResponse().
   */
  @Override
  public void update(Object event) {
    sendResponse(new Response(true, "BROADCAST_UPDATE", event));
  }

  /**
   * Mục đích: Đóng socket và dọn dẹp tài nguyên luồng của client.
   * Lý do: Giải phóng bộ nhớ và thông báo cho Server xóa kết nối này.
   * Triển khai: Gán running = false, đóng in/out/socket và gọi server.removeClient(this).
   */
  public void close() {
    running = false;
    try {
      if (in != null) in.close();
      if (out != null) out.close();
      if (socket != null && !socket.isClosed()) socket.close();
    } catch (IOException ignored) {
    }
    if (server != null) {
      server.removeClient(this);
    }
  }
}
