package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.PasswordToggle;
import com.team.auction.client.util.ThemeManager;
import com.team.auction.config.AppConfig;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

/**
 * Mục tiêu: Điều khiển màn hình Đăng nhập (login.fxml) theo mô hình MVC phía Client.
 * Lý do: Xác thực tài khoản qua ClientModel bất đồng bộ và điều hướng sang danh sách phiên đấu giá.
 * Triển khai: Gắn PasswordToggle, gửi LOGIN trên luồng nền, lưu session vào ClientModel và cập nhật UI qua Platform.runLater.
 */
public class LoginController {

  private static final String DEFAULT_HOST = "localhost";
  private static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private TextField passwordVisibleField;
  @FXML private ToggleButton togglePasswordButton;
  @FXML private Button loginButton;
  @FXML private Button themeToggleButton;
  @FXML private Label messageLabel;

  /**
   * Mục tiêu: Khởi tạo trạng thái ban đầu cho màn hình Đăng nhập sau khi nạp FXML.
   * Lý do: Kích hoạt nút con mắt ẩn/hiện mật khẩu và xóa thông báo cũ.
   * Triển khai: Gọi PasswordToggle.bind(...) và đặt chuỗi rỗng cho messageLabel.
   */
  @FXML
  public void initialize() {
    PasswordToggle.bind(passwordField, passwordVisibleField, togglePasswordButton);
    ThemeManager.updateToggleButton(themeToggleButton);
    String pendingNotice = ClientModel.getInstance().consumePendingLoginNotice();
    if (pendingNotice != null && !pendingNotice.isBlank()) {
      setMessage(pendingNotice, true);
    } else if (messageLabel != null) {
      messageLabel.setText("");
    }
  }

  /** Chuyển đổi chế độ Sáng / Tối cho toàn bộ ứng dụng. */
  @FXML
  public void handleToggleTheme() {
    if (themeToggleButton != null) {
      ThemeManager.toggle(themeToggleButton.getScene(), themeToggleButton);
    }
  }

  /**
   * Mục tiêu: Kiểm tra dữ liệu đầu vào và gửi yêu cầu LOGIN bất đồng bộ lên Server.
   * Lý do: Tránh chặn JavaFX Application Thread trong lúc kết nối TCP Socket và chờ phản hồi JSON.
   * Triển khai: Validate đầu vào, khóa nút Đăng nhập tạm thời, chạy luồng nền gọi ClientModel.sendAndWait().
   */
  @FXML
  public void handleLogin() {
    String username = usernameField != null ? usernameField.getText().trim() : "";
    String password = passwordField != null ? passwordField.getText() : "";

    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!", true);
      return;
    }

    setBusy(true);
    setMessage("Đang kết nối tới máy chủ...", false);

    Thread worker = new Thread(() -> performLogin(username, password), "client-login-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Thực thi gọi mạng LOGIN tới Server và xử lý kết quả phản hồi trên luồng nền.
   * Lý do: Tách bạch hoàn toàn logic mạng khỏi JavaFX Application Thread.
   * Triển khai: Đảm bảo kết nối Socket, gửi payload JSON, lưu thông tin user vào ClientModel và chuyển cảnh khi thành công.
   */
  private void performLogin(String username, String password) {
    try {
      ClientModel model = ClientModel.getInstance();
      model.ensureConnected(resolveServerHost(), AppConfig.getServerPort());

      Map<String, Object> payload = new HashMap<>();
      payload.put("username", username);
      payload.put("password", password);

      Response response = model.sendAndWait(ActionType.LOGIN.name(), payload, RESPONSE_TIMEOUT_MS);
      if (response == null) {
        setMessage("Máy chủ không phản hồi (hết thời gian chờ).", true);
        return;
      }

      if (response.isSuccess()) {
        applyLoginSession(model, username, response.getData());
        setMessage("Đăng nhập thành công!", false);
        ClientApp.switchScene("auction_list.fxml");
      } else {
        String err = response.getMessage();
        setMessage(err != null && !err.isBlank() ? err : "Sai tên đăng nhập hoặc mật khẩu!", true);
      }
    } catch (IOException e) {
      setMessage("Không thể kết nối tới máy chủ (" + resolveServerHost() + ":" + AppConfig.getServerPort() + ").", true);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      setMessage("Quá trình đăng nhập bị gián đoạn.", true);
    } catch (Exception e) {
      setMessage("Lỗi đăng nhập: " + e.getMessage(), true);
    } finally {
      setBusy(false);
    }
  }

  /**
   * Mục tiêu: Nạp thông tin người dùng từ dữ liệu phản hồi LOGIN vào ClientModel.
   * Lý do: Lưu sẵn userId, username, họ tên, vai trò, số dư và doanh thu cho toàn bộ các màn hình sau.
   * Triển khai: Đọc các khóa chuẩn từ Map phản hồi JSON (Gson deserialize Object thành Map).
   */
  private void applyLoginSession(ClientModel model, String fallbackUsername, Object data) {
    model.setUsername(fallbackUsername);
    if (!(data instanceof Map<?, ?> map)) {
      return;
    }
    String userId = extractString(map, "userId", "id");
    if (userId != null) {
      model.setUserId(userId);
    }
    String uname = extractString(map, "username");
    if (uname != null) {
      model.setUsername(uname);
    }
    String fullName = extractString(map, "fullName", "name");
    if (fullName != null) {
      model.setFullName(fullName);
    }
    String email = extractString(map, "email");
    if (email != null) {
      model.setEmail(email);
    }
    String role = extractString(map, "role");
    if (role != null) {
      model.setRole(role);
    }
    String status = extractString(map, "status");
    if (status != null) {
      model.setUserStatus(status);
    }
    BigDecimal balance = extractBigDecimal(map.get("balance"));
    if (balance != null) {
      model.setBalance(balance);
    }
    BigDecimal revenue = extractBigDecimal(map.get("revenue"));
    if (revenue != null) {
      model.setRevenue(revenue);
    }
  }

  /** Trích xuất giá trị chuỗi đầu tiên khác null theo danh sách khóa ưu tiên. */
  private String extractString(Map<?, ?> map, String... keys) {
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null && !val.toString().isBlank()) {
        return val.toString();
      }
    }
    return null;
  }

  /** Chuyển đổi an toàn giá trị số từ JSON (Double/Number/String) sang BigDecimal. */
  private BigDecimal extractBigDecimal(Object val) {
    if (val == null) {
      return null;
    }
    try {
      return new BigDecimal(val.toString());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /** Lấy địa chỉ host của Server từ biến môi trường SERVER_HOST hoặc mặc định localhost. */
  private String resolveServerHost() {
    String envHost = System.getenv("SERVER_HOST");
    return (envHost != null && !envHost.isBlank()) ? envHost.trim() : DEFAULT_HOST;
  }

  /**
   * Mục tiêu: Chuyển từ màn hình Đăng nhập sang màn hình Đăng ký tài khoản mới.
   * Lý do: Cho phép người dùng chưa có tài khoản tự đăng ký nhanh.
   * Triển khai: Gọi ClientApp.switchScene("register.fxml").
   */
  @FXML
  public void goToRegister() {
    ClientApp.switchScene("register.fxml");
  }

  /** Khóa hoặc mở lại nút Đăng nhập an toàn trên JavaFX Application Thread. */
  private void setBusy(boolean busy) {
    Platform.runLater(() -> {
      if (loginButton != null) {
        loginButton.setDisable(busy);
      }
    });
  }

  /**
   * Mục tiêu: Hiển thị thông báo lỗi hoặc trạng thái lên giao diện an toàn đa luồng.
   * Lý do: Đảm bảo mọi cập nhật Label đều chạy trên JavaFX Application Thread.
   * Triển khai: Bọc thao tác đổi styleClass và setText trong Platform.runLater().
   */
  protected void setMessage(String msg, boolean isError) {
    Platform.runLater(() -> {
      if (messageLabel == null) {
        return;
      }
      messageLabel.getStyleClass().removeAll("text-error", "text-success");
      messageLabel.getStyleClass().add(isError ? "text-error" : "text-success");
      messageLabel.setText(msg != null ? msg : "");
    });
  }
}
