  package com.team.auction.network.client;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
/**
 * Mục đích: Quản lý kết nối Socket từ Client đến Server.
 * Lý do: Cung cấp giao diện mạng đồng bộ/đơn giản cho GUI Controller gửi nhận Request/Response.
 * Triển khai: Thiết lập Socket kết nối đến Server, khởi tạo ObjectOutputStream và ObjectInputStream.
 */
public class ServerConnection {
  private Socket socket;
  private ObjectOutputStream out;
  private ObjectInputStream in;
  // =========================================================================
  // - socket: Socket (Kết nối TCP tới Server)
  // - out: ObjectOutputStream (Luồng gửi Request)
  // - in: ObjectInputStream (Luồng nhận Response)
  // =========================================================================

  
  private final BlockingQueue<Response> responseQueue = new LinkedBlockingQueue<>();
  private Consumer<Response> broadcastHandler;
  private Thread listenerThread;
  private volatile boolean listening;
  // =========================================================================
  // - Hàng đợi nhận response 1-1 từ sendRequest, để xử lý BROADCAST_UPDATE từ server mà không làm block luồng GUI
  // - Callback nhận broadcast realtime từ server, ví dụ để update GUI khi có BROADCAST_UPDATE
  // - Luồng riêng để liên tục nhận Response từ server, bao gồm cả BROADCAST_UPDATE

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
    // 1. Khởi tạo socket = new Socket(host, port)
    // 2. Mở out = new ObjectOutputStream(socket.getOutputStream()), gọi out.flush()
    // 3. Mở in = new ObjectInputStream(socket.getInputStream())
    this.socket = new Socket(host, port);
    this.out = new ObjectOutputStream(socket.getOutputStream());
    this.out.flush();
    this.in = new ObjectInputStream(socket.getInputStream());
    // Sửa lại để tự động gọi startListening() sau khi kết nối 
    startListening();
  }
  /**
   * Mục đích: Gửi một Request lên Server và chờ nhận gói tin Response phản hồi.
   * Lý do: Thực hiện giao tiếp yêu cầu - phản hồi đồng bộ giữa Client và Server.
   * Triển khai: Ghi request vào ObjectOutputStream, flush và gọi in.readObject() trả về Response.
   */
  public synchronized Response sendRequest(Request request) throws IOException, ClassNotFoundException {
    // 1. Kiểm tra socket và các luồng đã mở hay chưa
    // 2. Ghi request vào out và flush()
    // 3. Đọc đối tượng phản hồi từ in, ép kiểu sang Response và trả về

    //Nếu server gửi thêm BROADCAST_UPDATE thì client sẽ nhận được Response này và xử lý trong GUI Controller
    if (!isConnected()) {
      throw new IOException("Chưa kết nối tới Server");
    }
    out.writeObject(request);
    out.flush();
    // Sửa lại để đọc từ responseQueue trước, nếu không có thì mới đọc từ in.readObject()
    // return (Response) in.readObject();
    try {
        // Chờ tối đa 10 giây để listenerThread đẩy response vào queue
        Response response = responseQueue.poll(10, java.util.concurrent.TimeUnit.SECONDS);
        if (response == null) throw new IOException("Server không phản hồi trong 10 giây");
        return response;
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new IOException("Bị gián đoạn khi chờ phản hồi từ Server");
    }
  }

  /**
   * Mục đích: Đăng ký callback nhận thông báo broadcast realtime từ Server.
   * Lý do: Cho phép GUI cập nhật giá mới khi nhận BROADCAST_UPDATE mà không block luồng chính.
   * Triển khai: Lưu callback vào broadcastHandler để listenerThread gọi khi nhận sự kiện.
   */

  public void setBroadcastHandler(Consumer<Response> handler) {
      this.broadcastHandler = handler;
  }


  /**
   * Mục đích: Khởi động luồng lắng nghe riêng để đọc mọi Response từ Server.
   * Lý do: Tách việc đọc broadcast khỏi luồng gửi request, tránh deadlock.
   * Triển khai: Vòng lặp đọc in.readObject(), phân loại BROADCAST_UPDATE và response thường.
   */

  public void startListening() {
    listening = true;
    listenerThread = new Thread(() -> {
      while (listening) {
        try {
          Object obj = in.readObject();
          if (!(obj instanceof Response response)) continue; // Bỏ qua nếu không phải Response

          if ("BROADCAST_UPDATE".equals(response.getMessage())) {
            // Giao cho callback xử lý broadcast realtime
            if (broadcastHandler != null) {
              broadcastHandler.accept(response); // Gọi callback để update GUI
            }
          } else {
            // Response thông thường, đưa vào hàng đợi để sendRequest() lấy ra
            responseQueue.put(response);
          }
        } catch (Exception e) {
            break; // Ngắt vòng lặp nếu có lỗi, ví dụ server ngắt kết nối
        }
      }
    });

    listenerThread.setDaemon(true); // Đặt luồng listener là daemon để tự dừng khi JVM tắt
    listenerThread.start();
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
    // Sửa lại để dừng luồng listener trước khi đóng socket
    listening = false;
    if (listenerThread != null) {
      listenerThread.interrupt();
    }

    try {
      if (in != null) {
        in.close();
      }
      if (out != null) {
        out.close();
      }
      if (socket != null && !socket.isClosed()) {
        socket.close();
      }
    
    } catch (IOException e) {
      System.err.println("Lỗi khi đóng kết nối: " + e.getMessage());
    }
  }
}
