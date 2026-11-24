package com.team.auction.gui.controller;

import com.team.auction.gui.ClientSession;
import com.team.auction.model.Admin;
import com.team.auction.model.Bidder;
import com.team.auction.model.Seller;
import com.team.auction.model.User;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import java.io.IOException;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

/**
 * Mục đích: Điều khiển tương tác và xử lý dữ liệu cho màn hình Đăng nhập (login.fxml).
 * Lý do: Đóng vai trò Controller theo mô hình MVC, tách biệt giao diện hiển thị khỏi luồng nghiệp vụ.
 * Triển khai: Liên kết các trường @FXML với giao diện, validate dữ liệu đầu vào và gửi yêu cầu đăng nhập.
 */
public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private Label messageLabel;

  /**
   * Tài khoản demo dùng khi Server chưa bật (chế độ offline).
   * Key: username, Value: {password, User object}
   */
  private static final Map<String, User> DEMO_ACCOUNTS = Map.of(
      "toan",      new Bidder("u1", "toan",      "123", "Nguyễn Văn Toàn"),
      "phong",     new Seller("u2", "phong",     "456", "Lê Hải Phong"),
      "hoanganh",  new Admin ("u3", "hoanganh",  "789", "Vũ Hoàng Anh"),
      "tu",        new Bidder("u4", "tu",        "000", "Nguyễn Đình Tú")
  );

  public LoginController() {}

  /**
   * Mục đích: Xử lý sự kiện khi người dùng nhấn nút Đăng nhập.
   * Lý do: Xác thực người dùng trước khi chuyển sang màn hình danh sách phiên đấu giá.
   * Triển khai: Thử kết nối Server thật trước trên luồng nền; nếu Server chưa bật thì fallback sang tài khoản demo offline.
   */
  @FXML
  public void handleLogin() {
    String username = usernameField.getText().trim();
    String password = passwordField.getText().trim();

    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng điền đủ thông tin!", true);
      return;
    }

    setMessage("Đang kết nối tới máy chủ...", false);

    new Thread(() -> {
      // ── Thử kết nối Server thật ──────────────────────────────────────────
      try {
        ClientSession.ensureConnected("localhost", 8888);
        Request loginRequest = new Request("LOGIN", new Object[] { username, password });
        Response response = ClientSession.getConnection().sendRequest(loginRequest);

        if (response != null && response.isSuccess()) {
          if (response.getData() instanceof User) {
            ClientSession.setCurrentUser((User) response.getData());
          }
          Platform.runLater(() -> {
            try {
              navigateToAuctionList();
            } catch (Exception ex) {
              setMessage("Lỗi chuyển màn hình: " + ex.getMessage(), true);
            }
          });
          return;
        } else {
          String errorMsg = (response != null) ? response.getMessage() : "Đăng nhập không thành công!";
          setMessage(errorMsg, true);
          return;
        }

      } catch (IOException e) {
        // Server chưa bật → chuyển sang chế độ demo offline bên dưới
      } catch (Exception e) {
        setMessage("Lỗi: " + e.getMessage(), true);
        return;
      }

      // ── Chế độ OFFLINE / DEMO (khi Server chưa bật) ──────────────────────
      User demoUser = DEMO_ACCOUNTS.get(username);
      if (demoUser != null && demoUser.getPassword().equals(password)) {
        ClientSession.setCurrentUser(demoUser);
        Platform.runLater(() -> {
          setMessage("[Demo] Đăng nhập thành công!", false);
          try {
            navigateToAuctionList();
          } catch (Exception ex) {
            setMessage("Lỗi chuyển màn hình: " + ex.getMessage(), true);
          }
        });
      } else {
        setMessage("Sai tên đăng nhập hoặc mật khẩu! (Server offline - dùng tài khoản demo)", true);
      }
    }).start();
  }

  /** Chuyển màn hình sang danh sách đấu giá trên JavaFX Application Thread. */
  private void navigateToAuctionList() throws Exception {
    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/auction_list.fxml"));
    Parent root = loader.load();
    Stage stage = (Stage) usernameField.getScene().getWindow();
    stage.setScene(new Scene(root));
    stage.setTitle("VNA Online Auction - Sàn đấu giá trực tuyến");
    stage.setResizable(true);
    stage.centerOnScreen();
  }

  /**
   * Mục đích: Hiển thị thông báo trạng thái hoặc lỗi lên giao diện an toàn đa luồng.
   * Triển khai: Bọc trong Platform.runLater().
   */
  public void setMessage(String msg, boolean isError) {
    Platform.runLater(() -> {
      if (messageLabel != null) {
        if (isError) {
          messageLabel.setStyle("-fx-text-fill: red;");
        } else {
          messageLabel.setStyle("-fx-text-fill: green;");
        }
        messageLabel.setText(msg);
      }
    });
  }

  /**
   * Mục đích: Xóa sạch dữ liệu trong các trường nhập liệu.
   */
  public void clearFields() {
    Platform.runLater(() -> {
      if (usernameField != null) {
        usernameField.clear();
      }
      if (passwordField != null) {
        passwordField.clear();
      }
      if (messageLabel != null) {
        messageLabel.setText("");
      }
    });
  }
}
