package com.team.auction.gui.controller;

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

  public LoginController() {}

  /**
   * Mục đích: Xử lý sự kiện khi người dùng nhấn nút Đăng nhập.
   * Lý do: Xác thực người dùng trước khi chuyển sang màn hình danh sách phiên đấu giá.
   * Triển khai: Kiểm tra rỗng của username và password; hiển thị lỗi vào messageLabel nếu không hợp lệ.
   */
  @FXML
  public void handleLogin() {
    String username = usernameField.getText().trim();
    String password = passwordField.getText().trim();

    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng điền đủ thông tin!", true);
    } else {
      // Dữ liệu hợp lệ -> Chuyển cảnh sang màn hình sàn đấu giá (auction_list.fxml)
      try {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/auction_list.fxml"));
        Parent root = loader.load();

        // Lấy Stage (cửa sổ chính) hiện tại từ ô nhập liệu
        Stage stage = (Stage) usernameField.getScene().getWindow();

        // Gắn Scene mới và cập nhật tiêu đề, kích thước
        stage.setScene(new Scene(root));
        stage.setTitle("VNA Online Auction - Sàn đấu giá trực tuyến");
        stage.setResizable(true);
        stage.centerOnScreen();

      } catch (Exception e) {
        setMessage("Lỗi chuyển màn hình: " + e.getMessage(), true);
      }
    }
  }

  /**
   * Mục đích: Hiển thị thông báo trạng thái hoặc lỗi lên giao diện.
   * Lý do: Phản hồi trực quan kết quả thao tác cho người dùng.
   * Triển khai: Đặt text cho messageLabel và đổi màu chữ đỏ/xanh tương ứng.
   */
  public void setMessage(String msg, boolean isError) {
    if (isError) {
      messageLabel.setStyle("-fx-text-fill: red;");
    } else {
      messageLabel.setStyle("-fx-text-fill: green;");
    }
    messageLabel.setText(msg);
  }

  /**
   * Mục đích: Xóa sạch dữ liệu trong các trường nhập liệu.
   * Lý do: Làm mới form khi người dùng muốn nhập lại.
   * Triển khai: Gọi clear() trên các trường text.
   */
  public void clearFields() {
    if (usernameField != null) {
      usernameField.clear();
    }
    if (passwordField != null) {
      passwordField.clear();
    }
    if (messageLabel != null) {
      messageLabel.setText("");
    }
  }
}
