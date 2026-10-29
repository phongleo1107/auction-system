package com.team.auction.network.server;

import java.io.IOException;

/**
 * Mục đích: Điểm khởi chạy và quản lý Server Socket lắng nghe kết nối từ các Client.
 * Lý do: Đóng vai trò máy chủ tiếp nhận kết nối TCP tập trung cho toàn bộ hệ thống đấu giá.
 * Triển khai: Mở ServerSocket, lặp lắng nghe accept() và tạo Thread chạy ClientHandler cho từng kết nối.
 */
public class Server {

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính của Server Socket:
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
    // TODO: Sinh viên tự gán port
  }

  /**
   * Mục đích: Bắt đầu lắng nghe các kết nối từ Client trên cổng chỉ định.
   * Lý do: Tiếp nhận các kết nối mạng để hệ thống bắt đầu phục vụ người dùng.
   * Triển khai: Mở ServerSocket, chạy vòng lặp while(running) gọi accept() và khởi động ClientHandler.
   */
  public void start(int port) throws IOException {
    // TODO: Sinh viên tự cài đặt:
    // 1. Gán port, set running = true, mở ServerSocket(port)
    // 2. Lặp while(running):
    //    - clientSocket = serverSocket.accept()
    //    - tạo ClientHandler(clientSocket, this)
    //    - thêm vào clients (lưu ý thread-safe với synchronized)
    //    - khởi chạy luồng mới: new Thread(handler).start()
    throw new UnsupportedOperationException("TODO: Cài đặt start()");
  }

  /**
   * Mục đích: Dừng server và đóng toàn bộ socket lắng nghe.
   * Lý do: Giải phóng tài nguyên cổng mạng khi tắt ứng dụng server.
   * Triển khai: Gán running = false và đóng serverSocket.
   */
  public void stop() {
    // TODO: Sinh viên gán running = false và đóng serverSocket
    throw new UnsupportedOperationException("TODO: Cài đặt stop()");
  }

  /**
   * Mục đích: Hủy đăng ký client khi client ngắt kết nối.
   * Lý do: Quản lý chính xác danh sách kết nối còn hoạt động.
   * Triển khai: Xóa ClientHandler khỏi danh sách clients.
   */
  public void removeClient(ClientHandler handler) {
    // TODO: Sinh viên xóa handler khỏi danh sách clients (synchronized)
    throw new UnsupportedOperationException("TODO: Cài đặt removeClient()");
  }

  /**
   * Mục đích: Kiểm tra trạng thái hoạt động của server.
   * Lý do: Biết được server đang mở hay đã dừng.
   * Triển khai: Trả về cờ running.
   */
  public boolean isRunning() {
    // TODO: Sinh viên trả về cờ running sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt isRunning()");
  }
}
