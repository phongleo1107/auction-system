package com.team.auction.network.client;

import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import java.io.IOException;

/**
 * Mục đích: Quản lý kết nối Socket từ Client đến Server.
 * Lý do: Cung cấp giao diện mạng đồng bộ/đơn giản cho GUI Controller gửi nhận Request/Response.
 * Triển khai: Thiết lập Socket kết nối đến Server, khởi tạo ObjectOutputStream và ObjectInputStream.
 */
public class ServerConnection {

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính kết nối Socket phía Client:
  // - socket: Socket (Kết nối TCP tới Server)
  // - out: ObjectOutputStream (Luồng gửi Request)
  // - in: ObjectInputStream (Luồng nhận Response)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo đối tượng kết nối chưa mở socket.
   * Lý do: Cho phép khởi tạo trước khi người dùng nhấn nút kết nối hoặc đăng nhập.
   * Triển khai: Constructor mặc định.
   */
  public ServerConnection() {}

  /**
   * Mục đích: Mở kết nối Socket tới Server theo host và port.
   * Lý do: Tạo kênh truyền dữ liệu hai chiều với Auction Server.
   * Triển khai: Khởi tạo Socket, tạo ObjectOutputStream trước rồi flush, sau đó tạo ObjectInputStream.
   */
  public void connect(String host, int port) throws IOException {
    // TODO: Sinh viên tự cài đặt:
    // 1. Khởi tạo socket = new Socket(host, port)
    // 2. Mở out = new ObjectOutputStream(socket.getOutputStream()), gọi out.flush()
    // 3. Mở in = new ObjectInputStream(socket.getInputStream())
    throw new UnsupportedOperationException("TODO: Cài đặt connect()");
  }

  /**
   * Mục đích: Gửi một Request lên Server và chờ nhận gói tin Response phản hồi.
   * Lý do: Thực hiện giao tiếp yêu cầu - phản hồi đồng bộ giữa Client và Server.
   * Triển khai: Ghi request vào ObjectOutputStream, flush và gọi in.readObject() trả về Response.
   */
  public synchronized Response sendRequest(Request request) throws IOException, ClassNotFoundException {
    // TODO: Sinh viên tự cài đặt:
    // 1. Kiểm tra socket và các luồng đã mở hay chưa
    // 2. Ghi request vào out và flush()
    // 3. Đọc đối tượng phản hồi từ in, ép kiểu sang Response và trả về
    throw new UnsupportedOperationException("TODO: Cài đặt sendRequest()");
  }

  /**
   * Mục đích: Kiểm tra xem kết nối đến Server có đang hoạt động hay không.
   * Lý do: Kiểm tra trạng thái mạng trước khi gửi dữ liệu để tránh Exception.
   * Triển khai: Kiểm tra socket != null và socket.isConnected() && !socket.isClosed().
   */
  public boolean isConnected() {
    // TODO: Sinh viên kiểm tra socket != null && socket.isConnected() && !socket.isClosed()
    throw new UnsupportedOperationException("TODO: Cài đặt isConnected()");
  }

  /**
   * Mục đích: Đóng kết nối Socket và giải phóng tài nguyên mạng.
   * Lý do: Dọn dẹp luồng kết nối khi tắt ứng dụng hoặc đăng xuất.
   * Triển khai: Đóng các luồng in, out và socket nếu đang mở.
   */
  public void disconnect() {
    // TODO: Sinh viên đóng các luồng in, out và socket an toàn
    throw new UnsupportedOperationException("TODO: Cài đặt disconnect()");
  }
}
