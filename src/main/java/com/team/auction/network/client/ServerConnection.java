package com.team.auction.network.client;

import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 * Mục đích: Quản lý kết nối Socket từ Client đến Server.
 * Lý do: Cung cấp giao diện mạng đồng bộ/đơn giản cho GUI Controller gửi nhận Request/Response.
 * Triển khai: Thiết lập Socket kết nối đến Server, khởi tạo ObjectOutputStream và ObjectInputStream.
 */
public class ServerConnection {
  private Socket socket;
  private ObjectOutputStream out;
  private ObjectInputStream in;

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
    this.socket = new Socket(host, port);
    this.out = new ObjectOutputStream(socket.getOutputStream());
    this.out.flush();
    this.in = new ObjectInputStream(socket.getInputStream());
  }

  /**
   * Mục đích: Gửi một Request lên Server và chờ nhận gói tin Response phản hồi.
   * Lý do: Thực hiện giao tiếp yêu cầu - phản hồi đồng bộ giữa Client và Server.
   * Triển khai: Ghi request vào ObjectOutputStream, flush và gọi in.readObject() trả về Response.
   */
  public synchronized Response sendRequest(Request request) throws IOException, ClassNotFoundException {
    if (socket == null || socket.isClosed() || out == null || in == null) {
      throw new IOException("Chưa kết nối đến Server");
    }
    out.writeObject(request);
    out.flush();
    Object response = in.readObject();
    if (response instanceof Response res) {
      return res;
    }
    throw new IOException("Định dạng phản hồi không hợp lệ từ Server");
  }

  /**
   * Mục đích: Kiểm tra xem kết nối đến Server có đang hoạt động hay không.
   * Lý do: Kiểm tra trạng thái mạng trước khi gửi dữ liệu để tránh Exception.
   * Triển khai: Kiểm tra socket != null và socket.isConnected() && !socket.isClosed().
   */
  public boolean isConnected() {
    return socket != null && socket.isConnected() && !socket.isClosed();
  }

  /**
   * Mục đích: Đóng kết nối Socket và giải phóng tài nguyên mạng.
   * Lý do: Dọn dẹp luồng kết nối khi tắt ứng dụng hoặc đăng xuất.
   * Triển khai: Đóng các luồng in, out và socket nếu đang mở.
   */
  public void disconnect() {
    try {
      if (in != null) in.close();
      if (out != null) out.close();
      if (socket != null && !socket.isClosed()) socket.close();
    } catch (IOException ignored) {
    }
  }
}
