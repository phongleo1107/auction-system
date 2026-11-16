package com.team.auction.gui.controller;

import com.team.auction.gui.ClientSession;
import com.team.auction.model.User;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import java.io.IOException;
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
      return;
    }

    try {
      // 1. Đảm bảo Socket đã kết nối tới Server
      ClientSession.ensureConnected("localhost", 8888);

      // 2. Đóng gói gói tin Request("LOGIN", [username, password])
      Request loginRequest = new Request("LOGIN", new Object[] { username, password });

      // 3. Gửi Request và nhận phản hồi Response
      Response response = ClientSession.getConnection().sendRequest(loginRequest);

      // 4. Kiểm tra kết quả phản hồi từ Server
      if (response != null && response.isSuccess()) {
        // Lưu thông tin người dùng vào phiên
        if (response.getData() instanceof User) {
          ClientSession.setCurrentUser((User) response.getData());
        }

        // Chuyển cảnh sang màn hình sàn đấu giá (auction_list.fxml)
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/auction_list.fxml"));
        Parent root = loader.load();

        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.setTitle("VNA Online Auction - Sàn đấu giá trực tuyến");
        stage.setResizable(true);
        stage.centerOnScreen();

      } else {
        String errorMsg = (response != null) ? response.getMessage() : "Đăng nhập không thành công!";
        setMessage(errorMsg, true);
      }

    } catch (IOException e) {
      setMessage("Không thể kết nối đến máy chủ! (Vui lòng kiểm tra Server đã bật chưa)", true);
    } catch (Exception e) {
      setMessage("Lỗi: " + e.getMessage(), true);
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
