package com.team.auction.client.model;

import com.team.auction.client.ClientApp;
import com.team.auction.client.network.ServerConnection;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.protocol.ResponseStatus;
import com.team.auction.util.IdGenerator;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import javafx.application.Platform;

/**
 * Mục tiêu: Singleton lưu state người dùng hiện tại, cache danh sách phiên và điều phối Request/Response phía Client.
 * Lý do: Tách biệt hoàn toàn logic quản lý phiên và giao tiếp mạng khỏi các JavaFX Controller.
 * Triển khai: Dùng CompletableFuture theo requestId, hàng đợi theo action và Map callback cho sự kiện PUSH realtime.
 */
public final class ClientModel {

  private static ClientModel instance;
  private final ServerConnection connection = new ServerConnection();
  private final Map<String, BlockingQueue<Response>> responseQueues = new ConcurrentHashMap<>();
  private final Map<String, CompletableFuture<Response>> pendingRequests = new ConcurrentHashMap<>();
  private final Map<String, Consumer<Response>> pushHandlers = new ConcurrentHashMap<>();
  private final List<Map<String, Object>> cachedAuctions = new CopyOnWriteArrayList<>();
  private final Map<String, String> localItemImages = new ConcurrentHashMap<>();

  private String userId;
  private String username;
  private String fullName;
  private String email;
  private String role;
  private String userStatus;
  private BigDecimal balance = BigDecimal.ZERO;
  private BigDecimal revenue = BigDecimal.ZERO;
  private String avatarPath;
  private String selectedAuctionId;
  private volatile String pendingLoginNotice;

  /** Ngăn khởi tạo trực tiếp từ bên ngoài để đảm bảo mẫu Singleton. */
  private ClientModel() {}

  /**
   * Mục tiêu: Lấy thể hiện Singleton duy nhất của ClientModel.
   * Lý do: Mọi màn hình JavaFX dùng chung một kết nối Socket và thông tin người dùng.
   * Triển khai: Khởi tạo lười đồng bộ hóa bằng synchronized.
   */
  public static synchronized ClientModel getInstance() {
    if (instance == null) {
      instance = new ClientModel();
    }
    return instance;
  }

  /**
   * Mục tiêu: Kết nối tới Server qua host và port chỉ định.
   * Lý do: Mở kênh NDJSON Socket và đăng ký hàm phân phối phản hồi onIncomingResponse.
   * Triển khai: Ủy quyền cho ServerConnection.connect.
   */
  public void connect(String host, int port) throws IOException {
    connection.connect(host, port, this::onIncomingResponse);
  }

  /**
   * Mục tiêu: Đảm bảo Client đã có kết nối mở tới Server trước khi gửi yêu cầu.
   * Lý do: Tránh mở trùng nhiều Socket khi người dùng thao tác liên tiếp.
   * Triển khai: Kiểm tra isConnected(), nếu chưa kết nối thì mới gọi connect().
   */
  public synchronized void ensureConnected(String host, int port) throws IOException {
    if (!connection.isConnected()) {
      connect(host, port);
    }
  }

  /**
   * Mục tiêu: Kiểm tra trạng thái kết nối hiện tại tới Server.
   * Lý do: Cho phép các Controller xác định có thể gửi yêu cầu mạng hay không.
   * Triển khai: Gọi trực tiếp connection.isConnected().
   */
  public boolean isConnected() {
    return connection.isConnected();
  }

  /**
   * Mục tiêu: Đóng kết nối Socket tới Server và hủy các yêu cầu đang chờ.
   * Lý do: Giải phóng tài nguyên mạng sạch sẽ khi đăng xuất hoặc đóng ứng dụng.
   * Triển khai: Đóng ServerConnection và hoàn tất các CompletableFuture đang chờ với giá trị null.
   */
  public void disconnect() {
    connection.disconnect();
    pendingRequests.values().forEach(future -> future.complete(null));
    pendingRequests.clear();
  }

  /**
   * Mục tiêu: Xóa toàn bộ thông tin phiên đăng nhập hiện tại của người dùng.
   * Lý do: Đảm bảo không còn dữ liệu tài khoản cũ sau khi người dùng bấm Đăng xuất.
   * Triển khai: Reset các trường user, xóa cache phiên, xóa push handler và ngắt kết nối Socket.
   */
  public void clearSession() {
    this.userId = null;
    this.username = null;
    this.fullName = null;
    this.email = null;
    this.role = null;
    this.userStatus = null;
    this.balance = BigDecimal.ZERO;
    this.revenue = BigDecimal.ZERO;
    this.avatarPath = null;
    this.selectedAuctionId = null;
    this.cachedAuctions.clear();
    this.pushHandlers.clear();
    this.responseQueues.clear();
    disconnect();
  }

  /**
   * Mục tiêu: Tạo và gửi Request kèm action và dữ liệu lên Server.
   * Lý do: Cung cấp cách gửi không chặn luồng cho các Controller.
   * Triển khai: Sinh requestId duy nhất bằng IdGenerator rồi gọi connection.send().
   */
  public void sendRequest(String action, Map<String, Object> data) {
    connection.send(new Request(action, data, IdGenerator.nextId()));
  }

  /**
   * Mục tiêu: Gửi Request và chờ đúng Response khớp requestId trong thời gian giới hạn.
   * Lý do: Tránh nhầm lẫn phản hồi khi có nhiều yêu cầu cùng action gửi gần nhau.
   * Triển khai: Đăng ký CompletableFuture theo requestId trước khi gửi, chờ theo timeoutMs rồi dọn map.
   */
  public Response sendAndWait(String action, Map<String, Object> data, long timeoutMs)
      throws InterruptedException {
    String requestId = IdGenerator.nextId();
    CompletableFuture<Response> future = new CompletableFuture<>();
    pendingRequests.put(requestId, future);
    try {
      connection.send(new Request(action, data, requestId));
      return future.get(timeoutMs, TimeUnit.MILLISECONDS);
    } catch (TimeoutException | ExecutionException e) {
      return null;
    } finally {
      pendingRequests.remove(requestId);
    }
  }

  /**
   * Mục tiêu: Chờ và lấy Response tương ứng với action trong khoảng thời gian giới hạn.
   * Lý do: Hỗ trợ các luồng gọi tách biệt giữa sendRequest và chờ kết quả theo tên action.
   * Triển khai: Poll trên BlockingQueue tương ứng trong responseQueues.
   */
  public Response waitForResponse(String action, long timeoutMs) throws InterruptedException {
    BlockingQueue<Response> q =
        responseQueues.computeIfAbsent(action, k -> new LinkedBlockingQueue<>());
    return q.poll(timeoutMs, TimeUnit.MILLISECONDS);
  }

  /**
   * Mục tiêu: Đăng ký hàm xử lý cho sự kiện PUSH realtime theo action.
   * Lý do: Giúp các màn hình (như Phòng đấu giá) nhận cập nhật giá và đếm ngược ngay lập tức.
   * Triển khai: Lưu Consumer theo khóa action vào pushHandlers.
   */
  public void registerPushHandler(String action, Consumer<Response> handler) {
    if (action != null && handler != null) {
      pushHandlers.put(action, handler);
    }
  }

  /**
   * Mục tiêu: Hủy đăng ký hàm xử lý sự kiện PUSH theo action.
   * Lý do: Tránh rò rỉ tham chiếu UI khi người dùng rời khỏi màn hình hiện tại.
   * Triển khai: Xóa khóa action khỏi pushHandlers.
   */
  public void unregisterPushHandler(String action) {
    if (action != null) {
      pushHandlers.remove(action);
    }
  }

  /**
   * Mục tiêu: Phân loại và điều phối Response nhận được vào xử lý FORCE_LOGOUT, callback PUSH, Future hoặc hàng đợi.
   * Lý do: Tách bạch thông điệp đẩy realtime khỏi phản hồi trực tiếp và tự động đăng xuất khi tài khoản bị khóa.
   * Triển khai: Nếu action là FORCE_LOGOUT thì xóa phiên và quay về login.fxml; nếu PUSH thì gọi pushHandlers.
   */
  public void onIncomingResponse(Response res) {
    if (res == null) {
      return;
    }
    if (ActionType.FORCE_LOGOUT.name().equalsIgnoreCase(res.getAction())) {
      handleForceLogout(res);
      return;
    }
    if (res.getStatus() == ResponseStatus.PUSH) {
      Consumer<Response> handler = pushHandlers.get(res.getAction());
      if (handler != null) {
        handler.accept(res);
      }
      return;
    }
    if (res.getRequestId() != null) {
      CompletableFuture<Response> pending = pendingRequests.remove(res.getRequestId());
      if (pending != null) {
        pending.complete(res);
        return;
      }
    }
    if (res.getAction() != null) {
      responseQueues.computeIfAbsent(res.getAction(), k -> new LinkedBlockingQueue<>()).offer(res);
    }
  }

  /**
   * Mục tiêu: Xử lý sự kiện FORCE_LOGOUT từ Server khi tài khoản hiện tại bị Admin khóa.
   * Lý do: Buộc phiên làm việc kết thúc ngay lập tức, hiển thị thông báo rõ ràng và đưa người dùng về màn hình đăng nhập.
   * Triển khai: Lưu thông báo vào pendingLoginNotice, gọi clearSession() và chuyển về login.fxml an toàn qua Platform.runLater().
   */
  protected void handleForceLogout(Response res) {
    String rawMsg = res != null ? res.getMessage() : null;
    String notice = (rawMsg != null && !rawMsg.isBlank()) ? rawMsg.trim() : "Tài khoản đã bị khóa";
    clearSession();
    this.pendingLoginNotice = notice;
    try {
      if (ClientApp.getPrimaryStage() != null) {
        Platform.runLater(() -> ClientApp.switchScene("login.fxml"));
      }
    } catch (IllegalStateException ignored) {
      // Cho phép chạy an toàn trong môi trường unit test không khởi tạo JavaFX Toolkit
    }
  }

  /** Lấy và xóa thông báo đang chờ hiển thị trên màn hình đăng nhập (ví dụ sau FORCE_LOGOUT). */
  public String consumePendingLoginNotice() {
    String msg = this.pendingLoginNotice;
    this.pendingLoginNotice = null;
    return msg;
  }

  /** Lưu ánh xạ cục bộ URI ảnh cho sản phẩm mới tạo để hiển thị ngay trên trang chính và phòng đấu giá. */
  public void putLocalItemImage(String key, String imageUri) {
    if (key != null && !key.isBlank() && imageUri != null && !imageUri.isBlank()) {
      localItemImages.put(key.trim().toLowerCase(Locale.ROOT), imageUri.trim());
    }
  }

  /** Tra cứu URI ảnh cục bộ đã lưu theo itemId hoặc tên sản phẩm. */
  public String findLocalItemImage(String itemId, String itemName) {
    if (itemId != null && !itemId.isBlank()) {
      String byId = localItemImages.get(itemId.trim().toLowerCase(Locale.ROOT));
      if (byId != null) {
        return byId;
      }
    }
    if (itemName != null && !itemName.isBlank()) {
      return localItemImages.get(itemName.trim().toLowerCase(Locale.ROOT));
    }
    return null;
  }

  /**
   * Mục tiêu: Kiểm tra người dùng hiện tại có vai trò Quản trị viên (ADMIN) hay không.
   * Lý do: Phục vụ ẩn/hiện nút Quản trị trên thanh điều hướng theo phân quyền.
   * Triển khai: So sánh không phân biệt hoa thường trường role với "ADMIN".
   */
  public boolean isAdmin() {
    return role != null && "ADMIN".equalsIgnoreCase(role.trim());
  }

  /**
   * Mục tiêu: Lấy danh sách phiên đấu giá đã lưu đệm (cache) phía Client.
   * Lý do: Cho phép lọc trạng thái/danh mục và tìm kiếm tức thì mà không cần gọi lại Server liên tục.
   * Triển khai: Trả về danh sách chỉ đọc bọc cachedAuctions.
   */
  public List<Map<String, Object>> getCachedAuctions() {
    return Collections.unmodifiableList(cachedAuctions);
  }

  /**
   * Mục tiêu: Cập nhật danh sách phiên đấu giá trong bộ nhớ đệm phía Client.
   * Lý do: Đồng bộ cache mỗi khi tải lại danh sách từ Server.
   * Triển khai: Xóa danh sách cũ và nạp toàn bộ phần tử mới vào CopyOnWriteArrayList.
   */
  public void setCachedAuctions(List<Map<String, Object>> auctions) {
    cachedAuctions.clear();
    if (auctions != null) {
      cachedAuctions.addAll(auctions);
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

  /** Lấy họ và tên của người dùng hiện tại. */
  public String getFullName() {
    return fullName;
  }

  /** Cập nhật họ và tên của người dùng hiện tại. */
  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  /** Lấy địa chỉ email của người dùng hiện tại. */
  public String getEmail() {
    return email;
  }

  /** Cập nhật địa chỉ email của người dùng hiện tại. */
  public void setEmail(String email) {
    this.email = email;
  }

  /** Lấy vai trò của người dùng hiện tại. */
  public String getRole() {
    return role;
  }

  /** Cập nhật vai trò cho người dùng hiện tại. */
  public void setRole(String role) {
    this.role = role;
  }

  /** Lấy trạng thái tài khoản của người dùng hiện tại. */
  public String getUserStatus() {
    return userStatus;
  }

  /** Cập nhật trạng thái tài khoản của người dùng hiện tại. */
  public void setUserStatus(String userStatus) {
    this.userStatus = userStatus;
  }

  /** Lấy số dư khả dụng hiện tại của người dùng. */
  public BigDecimal getBalance() {
    return balance != null ? balance : BigDecimal.ZERO;
  }

  /** Cập nhật số dư khả dụng của người dùng. */
  public void setBalance(BigDecimal balance) {
    this.balance = balance != null ? balance : BigDecimal.ZERO;
  }

  /** Lấy tổng doanh thu của người dùng. */
  public BigDecimal getRevenue() {
    return revenue != null ? revenue : BigDecimal.ZERO;
  }

  /** Cập nhật tổng doanh thu của người dùng. */
  public void setRevenue(BigDecimal revenue) {
    this.revenue = revenue != null ? revenue : BigDecimal.ZERO;
  }

  /** Lấy đường dẫn ảnh đại diện của người dùng. */
  public String getAvatarPath() {
    return avatarPath;
  }

  /** Cập nhật đường dẫn ảnh đại diện của người dùng. */
  public void setAvatarPath(String avatarPath) {
    this.avatarPath = avatarPath;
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
