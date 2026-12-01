package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.PasswordToggle;
import java.math.BigDecimal;
import java.util.regex.Pattern;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

/**
 * Mục tiêu: Điều khiển màn hình Đăng ký tài khoản mới (register.fxml).
 * Lý do: Kiểm tra hợp lệ họ tên, tên đăng nhập, email, mật khẩu >= 6 ký tự và số dư ban đầu > 0.
 * Triển khai: Gắn PasswordToggle, MoneyInputFormatter và tách hàm validate thuần dễ kiểm thử.
 */
public class RegisterController {

  private static final int MIN_PASSWORD_LENGTH = 6;
  private static final Pattern EMAIL_PATTERN =
      Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

  @FXML private TextField fullNameField;
  @FXML private TextField usernameField;
  @FXML private TextField emailField;
  @FXML private PasswordField passwordField;
  @FXML private TextField passwordVisibleField;
  @FXML private ToggleButton togglePasswordButton;
  @FXML private TextField balanceField;
  @FXML private Button registerButton;
  @FXML private Label messageLabel;

  /**
   * Mục tiêu: Khởi tạo trạng thái ban đầu và gắn tiện ích nhập liệu cho màn hình Đăng ký.
   * Lý do: Hỗ trợ ẩn/hiện mật khẩu và tự động định dạng số dư theo dấu phẩy (VD: 1,000,000).
   * Triển khai: Gọi PasswordToggle.bind(...) và MoneyInputFormatter.attach(balanceField).
   */
  @FXML
  public void initialize() {
    PasswordToggle.bind(passwordField, passwordVisibleField, togglePasswordButton);
    MoneyInputFormatter.attach(balanceField);
    if (messageLabel != null) {
      messageLabel.setText("");
    }
  }

  /**
   * Mục tiêu: Kiểm tra toàn bộ dữ liệu nhập trên form khi người dùng nhấn nút Đăng ký.
   * Lý do: Đảm bảo mọi ràng buộc nghiệp vụ cơ bản đạt chuẩn trước khi gửi yêu cầu lên Server.
   * Triển khai: Gọi validateBasicInfo(...) và validatePasswordAndBalance(...) để kiểm tra đầy đủ 5 trường.
   */
  @FXML
  public void handleRegister() {
    String fullName = fullNameField != null ? fullNameField.getText().trim() : "";
    String username = usernameField != null ? usernameField.getText().trim() : "";
    String email = emailField != null ? emailField.getText().trim() : "";
    String password = passwordField != null ? passwordField.getText() : "";
    String balanceText = balanceField != null ? balanceField.getText().trim() : "";

    String basicError = validateBasicInfo(fullName, username, email);
    if (basicError != null) {
      setMessage(basicError, true);
      return;
    }

    String securityError = validatePasswordAndBalance(password, balanceText);
    if (securityError != null) {
      setMessage(securityError, true);
      return;
    }

    setMessage("Đang gửi yêu cầu đăng ký tới máy chủ...", false);
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ họ tên, tên đăng nhập và định dạng email.
   * Lý do: Tách logic kiểm tra thuần khỏi JavaFX control để tái sử dụng và viết unit test.
   * Triển khai: Kiểm tra rỗng, không chứa khoảng trắng trong username và khớp EMAIL_PATTERN.
   */
  public static String validateBasicInfo(String fullName, String username, String email) {
    if (fullName == null || fullName.isBlank()) {
      return "Vui lòng nhập họ và tên!";
    }
    if (username == null || username.isBlank()) {
      return "Vui lòng nhập tên đăng nhập!";
    }
    if (username.contains(" ")) {
      return "Tên đăng nhập không được chứa khoảng trắng!";
    }
    if (!isValidEmail(email)) {
      return "Email không đúng định dạng (VD: ten@gmail.com)!";
    }
    return null;
  }

  /**
   * Mục tiêu: Kiểm tra mật khẩu tối thiểu 6 ký tự và số dư ban đầu lớn hơn 0.
   * Lý do: Đáp ứng đúng yêu cầu bảo mật tối thiểu và định dạng tiền tệ của màn hình Đăng ký.
   * Triển khai: Kiểm tra độ dài password >= 6 và parse số dư bằng MoneyInputFormatter.parseAmount().
   */
  public static String validatePasswordAndBalance(String password, String balanceText) {
    if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
      return "Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự!";
    }
    BigDecimal balance = MoneyInputFormatter.parseAmount(balanceText);
    if (balance == null || balance.compareTo(BigDecimal.ZERO) <= 0) {
      return "Số dư ban đầu phải là số lớn hơn 0 (VD: 1,000,000)!";
    }
    return null;
  }

  /**
   * Mục tiêu: Kiểm tra chuỗi email có đúng định dạng hợp lệ hay không.
   * Lý do: Đáp ứng yêu cầu kiểm tra email đúng định dạng trên màn hình Đăng ký và Hồ sơ.
   * Triển khai: Đối chiếu chuỗi với biểu thức chính quy EMAIL_PATTERN.
   */
  public static boolean isValidEmail(String email) {
    return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
  }

  /**
   * Mục tiêu: Chuyển quay lại màn hình Đăng nhập.
   * Lý do: Cho phép người dùng đã có tài khoản quay về màn hình login.fxml nhanh chóng.
   * Triển khai: Gọi ClientApp.switchScene("login.fxml").
   */
  @FXML
  public void goToLogin() {
    ClientApp.switchScene("login.fxml");
  }

  /**
   * Mục tiêu: Hiển thị thông báo lỗi hoặc thành công lên giao diện an toàn đa luồng.
   * Lý do: Đảm bảo mọi thao tác cập nhật Label chạy trên JavaFX Application Thread.
   * Triển khai: Bọc đổi styleClass và setText trong Platform.runLater().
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
