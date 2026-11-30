package com.team.auction.client.model;

import com.team.auction.client.network.ServerConnection;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.protocol.ResponseStatus;
import com.team.auction.util.IdGenerator;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Mục tiêu: Singleton lưu state người dùng hiện tại và điều phối Request/Response phía Client.
 * Lý do: Tách biệt logic mạng khỏi các JavaFX Controller.
 * Triển khai: Quản lý hàng đợi phản hồi theo action và callback cho sự kiện PUSH realtime.
 */
public final class ClientModel {

  private static ClientModel instance;
  private final ServerConnection connection = new ServerConnection();
  private final Map<String, BlockingQueue<Response>> responseQueues = new ConcurrentHashMap<>();
  private final Map<String, Consumer<Response>> pushHandlers = new ConcurrentHashMap<>();

  private String userId;
  private String username;
  private String role;
  private String selectedAuctionId;

  /** Ngăn khởi tạo trực tiếp từ bên ngoài để đảm bảo mẫu Singleton. */
  private ClientModel() {}

  /** Lấy thể hiện Singleton duy nhất của ClientModel. */
  public static synchronized ClientModel getInstance() {
    if (instance == null) {
      instance = new ClientModel();
    }
    return instance;
  }

  /** Kết nối tới Server qua host và port chỉ định. */
  public void connect(String host, int port) throws IOException {
    connection.connect(host, port, this::onIncomingResponse);
  }

  /** Kiểm tra trạng thái kết nối hiện tại tới Server. */
  public boolean isConnected() {
    return connection.isConnected();
  }

  /** Tạo và gửi Request kèm action và dữ liệu lên Server. */
  public void sendRequest(String action, Map<String, Object> data) {
    connection.send(new Request(action, data, IdGenerator.nextId()));
  }

  /** Chờ và lấy Response tương ứng với action trong khoảng thời gian giới hạn. */
  public Response waitForResponse(String action, long timeoutMs) throws InterruptedException {
    BlockingQueue<Response> q = responseQueues.computeIfAbsent(action, k -> new LinkedBlockingQueue<>());
    return q.poll(timeoutMs, TimeUnit.MILLISECONDS);
  }

  /** Đăng ký hàm xử lý cho sự kiện PUSH realtime theo action. */
  public void registerPushHandler(String action, Consumer<Response> handler) {
    if (action != null && handler != null) {
      pushHandlers.put(action, handler);
    }
  }

  /** Phân loại và điều phối Response nhận được vào callback PUSH hoặc hàng đợi. */
  private void onIncomingResponse(Response res) {
    if (res.getStatus() == ResponseStatus.PUSH) {
      Consumer<Response> handler = pushHandlers.get(res.getAction());
      if (handler != null) {
        handler.accept(res);
      }
      return;
    }
    if (res.getAction() != null) {
      responseQueues.computeIfAbsent(res.getAction(), k -> new LinkedBlockingQueue<>()).offer(res);
    }
  }

  /** Lấy mã định danh của người dùng hiện tại. */
  public String getUserId() {
    return userId;
  }

  /** Cập nhật mã định danh cho người dùng hiện tại. */
  public void setUserId(String userId) {
    this.userId = userId;
  }

  /** Lấy tên đăng nhập của người dùng hiện tại. */
  public String getUsername() {
    return username;
  }

  /** Cập nhật tên đăng nhập cho người dùng hiện tại. */
  public void setUsername(String username) {
    this.username = username;
  }

  /** Lấy vai trò của người dùng hiện tại. */
  public String getRole() {
    return role;
  }

  /** Cập nhật vai trò cho người dùng hiện tại. */
  public void setRole(String role) {
    this.role = role;
  }

  /** Lấy mã phiên đấu giá đang được chọn. */
  public String getSelectedAuctionId() {
    return selectedAuctionId;
  }

  /** Cập nhật mã phiên đấu giá đang được chọn. */
  public void setSelectedAuctionId(String selectedAuctionId) {
    this.selectedAuctionId = selectedAuctionId;
  }
}
