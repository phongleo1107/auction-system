package com.team.auction.gui.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Mục đích: Điều khiển tương tác và xử lý dữ liệu cho màn hình Đăng nhập (login.fxml).
 * Lý do: Đóng vai trò Controller theo mô hình MVC, tách biệt giao diện hiển thị khỏi luồng nghiệp vụ.
 * Triển khai: Liên kết các trường @FXML với giao diện, validate dữ liệu đầu vào và gửi yêu cầu đăng nhập.
 */
public class LoginController {

  @FXML
  private TextField usernameField;

  @FXML
  private PasswordField passwordField;

  @FXML
  private Label messageLabel;

  /**
   * Mục đích: Khởi tạo controller.
   * Lý do: JavaFX tự động gọi sau khi load xong file FXML.
   * Triển khai: Constructor mặc định.
   */
  public LoginController() {}

  /**
   * Mục đích: Xử lý sự kiện khi người dùng nhấn nút Đăng nhập.
   * Lý do: Xác thực người dùng trước khi chuyển sang màn hình danh sách phiên đấu giá.
   * Triển khai: Kiểm tra rỗng của username và password; hiển thị lỗi vào messageLabel nếu không hợp lệ.
   */
  @FXML
  public void handleLogin() {
    String username = usernameField != null ? usernameField.getText().trim() : "";
    String password = passwordField != null ? passwordField.getText().trim() : "";

    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu!", true);
      return;
    }

    setMessage("Đang đăng nhập tài khoản: " + username, false);
    // TODO: Gửi yêu cầu Request đăng nhập lên Server thông qua ServerConnection
  }

  /**
   * Mục đích: Hiển thị thông báo trạng thái hoặc lỗi lên giao diện.
   * Lý do: Phản hồi trực quan kết quả thao tác cho người dùng.
   * Triển khai: Đặt text cho messageLabel và đổi màu chữ đỏ/xanh tương ứng.
   */
  public void setMessage(String message, boolean isError) {
    if (messageLabel != null) {
      messageLabel.setText(message);
      messageLabel.setStyle(isError ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
  }

  /**
   * Mục đích: Xóa sạch dữ liệu trong các trường nhập liệu.
   * Lý do: Làm mới form khi người dùng muốn nhập lại.
   * Triển khai: Gọi clear() trên các trường text.
   */
  public void clearFields() {
    if (usernameField != null) usernameField.clear();
    if (passwordField != null) passwordField.clear();
    if (messageLabel != null) messageLabel.setText("");
  }
}
