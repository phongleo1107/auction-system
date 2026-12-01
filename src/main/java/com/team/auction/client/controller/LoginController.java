package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.util.PasswordToggle;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

/**
 * Mục tiêu: Điều khiển màn hình Đăng nhập (login.fxml) theo mô hình MVC phía Client.
 * Lý do: Xác thực dữ liệu nhập, hỗ trợ ẩn/hiện mật khẩu và điều hướng sang Đăng ký hoặc Danh sách phiên.
 * Triển khai: Gắn PasswordToggle trong initialize(), validate đầu vào và cập nhật thông báo bằng Platform.runLater.
 */
public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private TextField passwordVisibleField;
  @FXML private ToggleButton togglePasswordButton;
  @FXML private Button loginButton;
  @FXML private Label messageLabel;

  /**
   * Mục tiêu: Khởi tạo trạng thái ban đầu cho màn hình Đăng nhập sau khi nạp FXML.
   * Lý do: Kích hoạt nút con mắt ẩn/hiện mật khẩu và xóa thông báo cũ.
   * Triển khai: Gọi PasswordToggle.bind(...) và đặt chuỗi rỗng cho messageLabel.
   */
  @FXML
  public void initialize() {
    PasswordToggle.bind(passwordField, passwordVisibleField, togglePasswordButton);
    if (messageLabel != null) {
      messageLabel.setText("");
    }
  }

  /**
   * Mục tiêu: Kiểm tra dữ liệu đầu vào khi người dùng nhấn nút Đăng nhập.
   * Lý do: Ngăn gửi yêu cầu rỗng lên Server và thông báo lỗi rõ ràng trên giao diện.
   * Triển khai: Kiểm tra username và password không trống trước khi thực hiện luồng đăng nhập.
   */
  @FXML
  public void handleLogin() {
    String username = usernameField != null ? usernameField.getText().trim() : "";
    String password = passwordField != null ? passwordField.getText() : "";

    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!", true);
      return;
    }
    setMessage("Đang kết nối tới máy chủ...", false);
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
