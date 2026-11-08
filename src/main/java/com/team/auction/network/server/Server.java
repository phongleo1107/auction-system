package com.team.auction.network.server;

import java.io.IOException; 
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

/**
 * Mục đích: Điểm khởi chạy và quản lý Server Socket lắng nghe kết nối từ các Client.
 * Lý do: Đóng vai trò máy chủ tiếp nhận kết nối TCP tập trung cho toàn bộ hệ thống đấu giá.
 * Triển khai: Mở ServerSocket, lặp lắng nghe accept() và tạo Thread chạy ClientHandler cho từng kết nối.
 */
public class Server {
  private int port;
  private volatile boolean running;
  private ServerSocket serverSocket;
  private List<ClientHandler> clients = new java.util.ArrayList<>();
  // =========================================================================
  // - port: int (Cổng lắng nghe của server)
  // - running: volatile boolean (Cờ kiểm soát vòng lặp lắng nghe)
  // - serverSocket: ServerSocket (Socket máy chủ TCP)
  // - clients: List<ClientHandler> (Danh sách các client đang kết nối)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo đối tượng Server mặc định.
   * Lý do: Cho phép khởi tạo trước khi cấu hình cổng kết nối.
   * Triển khai: Constructor mặc định.
   */
  public Server() {}

  /**
   * Mục đích: Khởi tạo Server với cổng kết nối chỉ định.
   * Lý do: Cấu hình cổng mạng (ví dụ 8888) ngay khi khởi tạo.
   * Triển khai: Gán giá trị vào thuộc tính port.
   */
  public Server(int port) {
    this.port = port;
  }

  /**
   * Mục đích: Bắt đầu lắng nghe các kết nối từ Client trên cổng chỉ định.
   * Lý do: Tiếp nhận các kết nối mạng để hệ thống bắt đầu phục vụ người dùng.
   * Triển khai: Mở ServerSocket, chạy vòng lặp while(running) gọi accept() và khởi động ClientHandler.
   */
  public void start(int port) throws IOException {
    // 1. Gán port, set running = true, mở ServerSocket(port)
    // 2. Lặp while(running):
    //    - clientSocket = serverSocket.accept()
    //    - tạo ClientHandler(clientSocket, this)
    //    - thêm vào clients (lưu ý thread-safe với synchronized)
    //    - khởi chạy luồng mới: new Thread(handler).start()
    this.port = port;
    this.running = true;
    this.serverSocket = new ServerSocket(port);
    while (running) {
      try {
        Socket clientSocket = serverSocket.accept();
        ClientHandler handler = new ClientHandler(clientSocket, this);
        synchronized (clients) {
          clients.add(handler);
        }
        new Thread(handler).start();
      } catch (IOException e) {
        if (!running) {
          break;
        }
      }
    }
  }

  /**
   * Mục đích: Dừng server và đóng toàn bộ socket lắng nghe.
   * Lý do: Giải phóng tài nguyên cổng mạng khi tắt ứng dụng server.
   * Triển khai: Gán running = false và đóng serverSocket.
   */
  public void stop() {
    running = false;
    try {
      if (serverSocket != null && !serverSocket.isClosed()) {
        serverSocket.close();
      }
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  /**
   * Mục đích: Hủy đăng ký client khi client ngắt kết nối.
   * Lý do: Quản lý chính xác danh sách kết nối còn hoạt động.
   * Triển khai: Xóa ClientHandler khỏi danh sách clients.
   */
  public void removeClient(ClientHandler handler) {
    synchronized (clients) {
      clients.remove(handler);
    }
  }

  /**
   * Mục đích: Kiểm tra trạng thái hoạt động của server.
   * Lý do: Biết được server đang mở hay đã dừng.
   * Triển khai: Trả về cờ running.
   */
  public boolean isRunning() {
    return running;
  }
}
