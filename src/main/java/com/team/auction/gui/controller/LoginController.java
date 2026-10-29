package com.team.auction.gui.controller;

import javafx.fxml.FXML;

/**
 * Mục đích: Điều khiển tương tác và xử lý dữ liệu cho màn hình Đăng nhập (login.fxml).
 * Lý do: Đóng vai trò Controller theo mô hình MVC, tách biệt giao diện hiển thị khỏi luồng nghiệp vụ.
 * Triển khai: Liên kết các trường @FXML với giao diện, validate dữ liệu đầu vào và gửi yêu cầu đăng nhập.
 */
public class LoginController {

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thành phần @FXML tương ứng với login.fxml:
  // - @FXML private TextField usernameField;
  // - @FXML private PasswordField passwordField;
  // - @FXML private Label messageLabel;
  // =========================================================================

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
    // TODO: Sinh viên tự cài đặt:
    // 1. Lấy dữ liệu từ usernameField và passwordField (nhớ trim())
    // 2. Nếu một trong hai trường để trống -> gọi setMessage thông báo lỗi màu đỏ
    // 3. Nếu hợp lệ -> hiển thị thông báo sẵn sàng đăng nhập màu xanh
    throw new UnsupportedOperationException("TODO: Cài đặt handleLogin()");
  }

  /**
   * Mục đích: Hiển thị thông báo trạng thái hoặc lỗi lên giao diện.
   * Lý do: Phản hồi trực quan kết quả thao tác cho người dùng.
   * Triển khai: Đặt text cho messageLabel và đổi màu chữ đỏ/xanh tương ứng.
   */
  public void setMessage(String message, boolean isError) {
    // TODO: Sinh viên tự cài đặt gán message vào messageLabel và đổi style CSS màu chữ
    throw new UnsupportedOperationException("TODO: Cài đặt setMessage()");
  }

  /**
   * Mục đích: Xóa sạch dữ liệu trong các trường nhập liệu.
   * Lý do: Làm mới form khi người dùng muốn nhập lại.
   * Triển khai: Gọi clear() trên các trường text.
   */
  public void clearFields() {
    // TODO: Sinh viên gọi clear() trên các ô nhập liệu
    throw new UnsupportedOperationException("TODO: Cài đặt clearFields()");
  }
}
