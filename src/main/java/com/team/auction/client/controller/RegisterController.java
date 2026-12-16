package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.PasswordToggle;
import com.team.auction.client.util.ThemeManager;
import com.team.auction.config.AppConfig;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.util.Duration;

/**
 * Mục tiêu: Điều khiển màn hình Đăng ký tài khoản mới (register.fxml).
 * Lý do: Kiểm tra hợp lệ họ tên, tên đăng nhập, email, mật khẩu >= 6 ký tự, số dư > 0 và gửi REGISTER lên Server.
 * Triển khai: Gắn PasswordToggle, MoneyInputFormatter, chạy luồng nền gọi ClientModel.sendAndWait() và điều hướng về Login.
 */
public class RegisterController {

  private static final String DEFAULT_HOST = "localhost";
  private static final long RESPONSE_TIMEOUT_MS = 5000L;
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
  @FXML private Button themeToggleButton;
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
    ThemeManager.updateToggleButton(themeToggleButton);
    if (messageLabel != null) {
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
   * Mục tiêu: Kiểm tra dữ liệu nhập và gửi yêu cầu REGISTER bất đồng bộ lên Server.
   * Lý do: Ngăn gửi dữ liệu không hợp lệ và giữ giao diện JavaFX luôn mượt trong khi chờ phản hồi mạng.
   * Triển khai: Validate đủ 5 trường, khóa nút Đăng ký tạm thời và mở luồng nền gọi performRegister().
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

    BigDecimal balance = MoneyInputFormatter.parseAmount(balanceText);
    setBusy(true);
    setMessage("Đang gửi yêu cầu đăng ký tới máy chủ...", false);

    Thread worker =
        new Thread(
            () -> performRegister(fullName, username, email, password, balance),
            "client-register-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Thực thi gọi mạng REGISTER tới Server và xử lý phản hồi trên luồng nền.
   * Lý do: Đảm bảo luồng mạng tách biệt hoàn toàn khỏi JavaFX Application Thread.
   * Triển khai: Kết nối Socket, gửi payload JSON chứa thông tin tài khoản, chuyển về login.fxml khi thành công.
   */
  private void performRegister(
      String fullName, String username, String email, String password, BigDecimal balance) {
    try {
      ClientModel model = ClientModel.getInstance();
      model.ensureConnected(resolveServerHost(), AppConfig.getServerPort());

      Map<String, Object> payload = new HashMap<>();
      payload.put("fullName", fullName);
      payload.put("username", username);
      payload.put("email", email);
      payload.put("password", password);
      payload.put("balance", balance);

      Response response = model.sendAndWait(ActionType.REGISTER.name(), payload, RESPONSE_TIMEOUT_MS);
      if (response == null) {
        setMessage("Máy chủ không phản hồi (hết thời gian chờ).", true);
        return;
      }

      if (response.isSuccess()) {
        setMessage("Đăng ký thành công! Đang chuyển về màn hình đăng nhập...", false);
        Platform.runLater(() -> {
          PauseTransition delay = new PauseTransition(Duration.seconds(1.0));
          delay.setOnFinished(e -> ClientApp.switchScene("login.fxml"));
          delay.play();
        });
      } else {
        String err = response.getMessage();
        setMessage(err != null && !err.isBlank() ? err : "Đăng ký không thành công!", true);
      }
    } catch (IOException e) {
      setMessage(
          "Không thể kết nối tới máy chủ (" + resolveServerHost() + ":" + AppConfig.getServerPort() + ").",
          true);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      setMessage("Quá trình đăng ký bị gián đoạn.", true);
    } catch (Exception e) {
      setMessage("Lỗi đăng ký: " + e.getMessage(), true);
    } finally {
      setBusy(false);
    }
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

  /** Lấy địa chỉ host của Server từ biến môi trường SERVER_HOST hoặc mặc định localhost. */
  private String resolveServerHost() {
    String envHost = System.getenv("SERVER_HOST");
    return (envHost != null && !envHost.isBlank()) ? envHost.trim() : DEFAULT_HOST;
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

  /** Khóa hoặc mở lại nút Đăng ký an toàn trên JavaFX Application Thread. */
  private void setBusy(boolean busy) {
    Platform.runLater(() -> {
      if (registerButton != null) {
        registerButton.setDisable(busy);
      }
    });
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
