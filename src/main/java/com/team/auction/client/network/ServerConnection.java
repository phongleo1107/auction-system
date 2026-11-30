package com.team.auction.client.network;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.util.JsonHelper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Mục tiêu: Quản lý kết nối TCP Socket dạng NDJSON phía Client một cách an toàn và bền vững.
 * Lý do: Gửi Request JSON đồng bộ và đọc liên tục Response/Push trên luồng nền riêng không chặn UI.
 * Triển khai: Dùng Socket có timeout kết nối, BufferedReader/PrintWriter UTF-8 và luồng reader daemon chịu lỗi JSON.
 */
public class ServerConnection {

  private static final int CONNECT_TIMEOUT_MS = 3000;

  private Socket socket;
  private PrintWriter out;
  private BufferedReader in;
  private volatile boolean running;

  /**
   * Mục tiêu: Thiết lập kết nối TCP Socket tới Server và khởi chạy luồng đọc phản hồi.
   * Lý do: Cung cấp chữ ký ngắn gọn cho các luồng không cần lắng nghe sự kiện ngắt kết nối.
   * Triển khai: Gọi lại hàm connect đầy đủ với onDisconnect = null.
   */
  public void connect(String host, int port, Consumer<Response> onResponse) throws IOException {
    connect(host, port, onResponse, null);
  }

  /**
   * Mục tiêu: Thiết lập kết nối TCP Socket tới Server có hỗ trợ callback khi mất kết nối.
   * Lý do: Đảm bảo đóng kết nối cũ nếu có, tránh treo quá lâu khi Server tắt và thông báo mất mạng kịp thời.
   * Triển khai: Dùng InetSocketAddress với CONNECT_TIMEOUT_MS, khởi tạo luồng reader daemon xử lý từng dòng NDJSON.
   */
  public synchronized void connect(
      String host, int port, Consumer<Response> onResponse, Runnable onDisconnect)
      throws IOException {
    disconnect();

    Socket newSocket = new Socket();
    newSocket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);

    this.socket = newSocket;
    this.out = new PrintWriter(
        new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true);
    this.in = new BufferedReader(
        new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
    this.running = true;

    Thread reader = new Thread(() -> readLoop(onResponse, onDisconnect), "client-socket-reader");
    reader.setDaemon(true);
    reader.start();
  }

  /**
   * Mục tiêu: Vòng lặp đọc liên tục từng dòng JSON từ Server trên luồng nền.
   * Lý do: Tiếp nhận cả Response của yêu cầu trực tiếp lẫn sự kiện PUSH realtime mà không bị chết luồng vì 1 dòng lỗi.
   * Triển khai: Đọc từng dòng từ BufferedReader, bỏ qua dòng trống và bắt RuntimeException khi parse JSON.
   */
  private void readLoop(Consumer<Response> onResponse, Runnable onDisconnect) {
    try {
      String line;
      while (running && in != null && (line = in.readLine()) != null) {
        if (line.isBlank()) {
          continue;
        }
        try {
          Response res = JsonHelper.fromJson(line, Response.class);
          if (onResponse != null && res != null) {
            onResponse.accept(res);
          }
        } catch (RuntimeException ignored) {
          // Bỏ qua dòng JSON lỗi định dạng để giữ luồng đọc tiếp tục hoạt động
        }
      }
    } catch (IOException ignored) {
      // Kết nối đã đóng hoặc mất kết nối từ phía Server
    } finally {
      boolean wasRunning = running;
      running = false;
      if (wasRunning && onDisconnect != null) {
        onDisconnect.run();
      }
    }
  }

  /**
   * Mục tiêu: Gửi đồng bộ một Request dạng JSON (1 dòng NDJSON) qua kết nối Socket hiện tại.
   * Lý do: Tránh xen kẽ dữ liệu khi nhiều luồng gửi Request cùng lúc.
   * Triển khai: Đồng bộ hóa bằng synchronized và ghi 1 dòng JSON qua PrintWriter với autoFlush.
   */
  public synchronized void send(Request request) {
    if (out != null && request != null && isConnected()) {
      out.println(JsonHelper.toJson(request));
    }
  }

  /**
   * Mục tiêu: Kiểm tra Socket đã kết nối và luồng đọc vẫn đang hoạt động hay chưa.
   * Lý do: Giúp ClientModel biết chính xác khi nào cần kết nối lại tới Server.
   * Triển khai: Kiểm tra running, socket khác null, isConnected() và chưa đóng.
   */
  public boolean isConnected() {
    return running && socket != null && socket.isConnected() && !socket.isClosed();
  }

  /**
   * Mục tiêu: Dừng luồng đọc và giải phóng toàn bộ tài nguyên luồng/Socket tới Server.
   * Lý do: Tránh rò rỉ file descriptor khi đăng xuất, kết nối lại hoặc thoát ứng dụng.
   * Triển khai: Đặt running = false và đóng an toàn in, out, socket.
   */
  public synchronized void disconnect() {
    running = false;
    if (out != null) {
      out.close();
      out = null;
    }
    if (in != null) {
      try {
        in.close();
      } catch (IOException ignored) {
        // Bỏ qua lỗi khi đóng luồng đọc
      }
      in = null;
    }
    if (socket != null) {
      try {
        if (!socket.isClosed()) {
          socket.close();
        }
      } catch (IOException ignored) {
        // Bỏ qua lỗi khi đóng socket
      }
      socket = null;
    }
  }
}
