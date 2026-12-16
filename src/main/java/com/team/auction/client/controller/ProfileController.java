package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.PasswordToggle;
import com.team.auction.client.util.ThemeManager;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.io.File;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/**
 * Mục tiêu: Điều khiển màn hình Hồ sơ cá nhân (profile.fxml) theo mô hình MVC phía Client.
 * Lý do: Hiển thị thông tin tài khoản, số dư, doanh thu và thực hiện đổi mật khẩu, nạp tiền qua Server JSON.
 * Triển khai: Gọi GET_PROFILE, UPDATE_PASSWORD, TOP_UP bất đồng bộ trên luồng nền và cập nhật UI qua Platform.runLater.
 */
public class ProfileController {

  private static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML private ImageView avatarImageView;
  @FXML private Label avatarInitialLabel;
  @FXML private Label usernameLabel;
  @FXML private Label roleLabel;
  @FXML private Label statusLabel;
  @FXML private Label balanceLabel;
  @FXML private Label revenueLabel;

  @FXML private TextField topUpField;
  @FXML private Button topUpButton;
  @FXML private Label topUpMessageLabel;

  @FXML private TextField fullNameField;
  @FXML private TextField emailField;
  @FXML private Button saveProfileButton;
  @FXML private Label profileMessageLabel;

  @FXML private PasswordField oldPasswordField;
  @FXML private TextField oldPasswordVisibleField;
  @FXML private ToggleButton toggleOldPasswordButton;

  @FXML private PasswordField newPasswordField;
  @FXML private TextField newPasswordVisibleField;
  @FXML private ToggleButton toggleNewPasswordButton;

  @FXML private PasswordField confirmPasswordField;
  @FXML private TextField confirmPasswordVisibleField;
  @FXML private ToggleButton toggleConfirmPasswordButton;

  @FXML private Button changePasswordButton;
  @FXML private Button themeToggleButton;
  @FXML private Label passwordMessageLabel;

  /**
   * Mục tiêu: Khởi tạo màn hình Hồ sơ cá nhân sau khi FXML được nạp.
   * Lý do: Gắn tiện ích nhập liệu, hiển thị thông tin cục bộ ngay lập tức và đồng bộ mới nhất từ Server.
   * Triển khai: Gắn MoneyInputFormatter, 3 PasswordToggle, renderUserSummary() và gọi fetchProfileAsync().
   */
  @FXML
  public void initialize() {
    MoneyInputFormatter.attach(topUpField);
    PasswordToggle.bind(oldPasswordField, oldPasswordVisibleField, toggleOldPasswordButton);
    PasswordToggle.bind(newPasswordField, newPasswordVisibleField, toggleNewPasswordButton);
    PasswordToggle.bind(confirmPasswordField, confirmPasswordVisibleField, toggleConfirmPasswordButton);
    ThemeManager.updateToggleButton(themeToggleButton);
    renderUserSummary();
    applyAvatarImage(ClientModel.getInstance().getAvatarPath());
    fetchProfileAsync();
  }

  /** Chuyển đổi chế độ Sáng / Tối cho toàn bộ ứng dụng. */
  @FXML
  public void handleToggleTheme() {
    if (themeToggleButton != null) {
      ThemeManager.toggle(themeToggleButton.getScene(), themeToggleButton);
    }
  }

  /**
   * Mục tiêu: Đồng bộ hồ sơ người dùng mới nhất từ Server qua action GET_PROFILE trên luồng nền.
   * Lý do: Đảm bảo số dư và doanh thu trên màn hình luôn phản ánh đúng dữ liệu hiện tại của Server.
   * Triển khai: Kiểm tra isConnected(), gửi GET_PROFILE qua ClientModel.sendAndWait() và cập nhật ClientModel.
   */
  private void fetchProfileAsync() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      return;
    }
    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.GET_PROFILE.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess() && res.getData() instanceof Map<?, ?> map) {
          applyProfileMap(model, map);
          renderUserSummary();
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-profile-fetch");
    worker.setDaemon(true);
    worker.start();
  }

  /** Áp dụng dữ liệu hồ sơ nhận từ JSON Map vào ClientModel. */
  private void applyProfileMap(ClientModel model, Map<?, ?> map) {
    Object fullName = map.get("fullName");
    if (fullName != null && !fullName.toString().isBlank()) {
      model.setFullName(fullName.toString());
    }
    Object email = map.get("email");
    if (email != null && !email.toString().isBlank()) {
      model.setEmail(email.toString());
    }
    Object role = map.get("role");
    if (role != null && !role.toString().isBlank()) {
      model.setRole(role.toString());
    }
    Object status = map.get("status");
    if (status != null && !status.toString().isBlank()) {
      model.setUserStatus(status.toString());
    }
    BigDecimal balance = parseBigDecimal(map.get("balance"));
    if (balance != null) {
      model.setBalance(balance);
    }
    BigDecimal revenue = parseBigDecimal(map.get("revenue"));
    if (revenue != null) {
      model.setRevenue(revenue);
    }
  }

  /** Chuyển đổi an toàn giá trị số từ JSON sang BigDecimal. */
  private BigDecimal parseBigDecimal(Object raw) {
    if (raw == null) {
      return null;
    }
    try {
      return new BigDecimal(raw.toString());
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /**
   * Mục tiêu: Hiển thị thông tin tóm tắt tài khoản từ ClientModel lên giao diện an toàn đa luồng.
   * Lý do: Đảm bảo tên đăng nhập, vai trò, trạng thái, số dư và doanh thu luôn đồng bộ với phiên hiện tại.
   * Triển khai: Bọc toàn bộ cập nhật Label/TextField trong Platform.runLater().
   */
  protected void renderUserSummary() {
    ClientModel model = ClientModel.getInstance();
    Platform.runLater(() -> {
      String uname = model.getUsername() != null ? model.getUsername() : "-";
      if (usernameLabel != null) {
        usernameLabel.setText(uname);
      }
      if (avatarInitialLabel != null) {
        String source = (model.getFullName() != null && !model.getFullName().isBlank())
            ? model.getFullName()
            : uname;
        avatarInitialLabel.setText(source.substring(0, 1).toUpperCase(Locale.ROOT));
      }
      if (roleLabel != null) {
        roleLabel.setText(formatRoleDisplay(model.getRole()));
      }
      if (statusLabel != null) {
        statusLabel.setText(formatStatusDisplay(model.getUserStatus()));
      }
      if (balanceLabel != null) {
        balanceLabel.setText(MoneyInputFormatter.formatCommaVnd(model.getBalance()));
      }
      if (revenueLabel != null) {
        revenueLabel.setText(MoneyInputFormatter.formatCommaVnd(model.getRevenue()));
      }
      if (fullNameField != null && model.getFullName() != null) {
        fullNameField.setText(model.getFullName());
      }
      if (emailField != null && model.getEmail() != null) {
        emailField.setText(model.getEmail());
      }
    });
  }

  /**
   * Mục tiêu: Chuyển mã vai trò hệ thống sang nhãn hiển thị tiếng Việt.
   * Lý do: Giúp người dùng dễ nhận biết vai trò Bidder, Seller hoặc Admin trên giao diện.
   * Triển khai: Ánh xạ ADMIN -> Quản trị viên, SELLER -> Người bán, mặc định Người đấu giá.
   */
  public static String formatRoleDisplay(String role) {
    if (role == null || role.isBlank()) {
      return "Người đấu giá";
    }
    String normalized = role.trim().toUpperCase(Locale.ROOT);
    if ("ADMIN".equals(normalized)) {
      return "Quản trị viên";
    }
    if ("SELLER".equals(normalized)) {
      return "Người bán";
    }
    return "Người đấu giá";
  }

  /**
   * Mục tiêu: Chuyển mã trạng thái tài khoản sang nhãn tiếng Việt dễ đọc.
   * Lý do: Hiển thị rõ trạng thái hoạt động hoặc bị khóa trong bảng thông tin cá nhân.
   * Triển khai: Ánh xạ BANNED -> Đã khóa, các trạng thái còn lại -> Đang hoạt động.
   */
  public static String formatStatusDisplay(String status) {
    if (status != null && "BANNED".equalsIgnoreCase(status.trim())) {
      return "Đã khóa";
    }
    return "Đang hoạt động";
  }

  /**
   * Mục tiêu: Mở hộp thoại chọn tệp ảnh từ máy tính để cập nhật ảnh đại diện người dùng.
   * Lý do: Cho phép người dùng cá nhân hóa ảnh đại diện trên màn hình Hồ sơ và TopBar.
   * Triển khai: Dùng FileChooser lọc tệp ảnh (PNG, JPG, JPEG, GIF), lưu đường dẫn vào ClientModel và hiển thị bo tròn.
   */
  @FXML
  public void handleChangeAvatar() {
    FileChooser chooser = new FileChooser();
    chooser.setTitle("Chọn ảnh đại diện");
    chooser.getExtensionFilters().addAll(
        new FileChooser.ExtensionFilter(
            "Ảnh (*.png, *.jpg, *.jpeg, *.gif, *.bmp)",
            "*.png", "*.PNG", "*.jpg", "*.JPG", "*.jpeg", "*.JPEG", "*.gif", "*.GIF", "*.bmp", "*.BMP"),
        new FileChooser.ExtensionFilter("Tất cả tệp", "*.*"));

    Window owner = (avatarImageView != null && avatarImageView.getScene() != null)
        ? avatarImageView.getScene().getWindow()
        : ClientApp.getPrimaryStage();
    File selected = chooser.showOpenDialog(owner);
    if (selected != null && selected.exists()) {
      String uri = selected.toURI().toString();
      ClientModel.getInstance().setAvatarPath(uri);
      applyAvatarImage(uri);
    }
  }

  /**
   * Mục tiêu: Nạp ảnh đại diện từ URI/đường dẫn lên ImageView, cắt vuông chính giữa và bo tròn 96x96px.
   * Lý do: Tránh méo hình hoặc lệch vòng tròn cắt khi người dùng chọn ảnh hình chữ nhật.
   * Triển khai: Nạp Image đầy đủ độ phân giải, tính Rectangle2D vuông trung tâm, tắt preserveRatio và gắn Circle(48,48,48).
   */
  private void applyAvatarImage(String imageUri) {
    if (imageUri == null || imageUri.isBlank() || avatarImageView == null) {
      return;
    }
    Platform.runLater(() -> {
      try {
        Image img = new Image(imageUri, 0, 0, true, true, false);
        if (!img.isError() && img.getWidth() > 0 && img.getHeight() > 0) {
          double side = Math.min(img.getWidth(), img.getHeight());
          double offsetX = (img.getWidth() - side) / 2.0;
          double offsetY = (img.getHeight() - side) / 2.0;
          avatarImageView.setViewport(new Rectangle2D(offsetX, offsetY, side, side));
          avatarImageView.setPreserveRatio(false);
          avatarImageView.setFitWidth(96.0);
          avatarImageView.setFitHeight(96.0);
          avatarImageView.setSmooth(true);
          avatarImageView.setImage(img);
          avatarImageView.setClip(new Circle(48.0, 48.0, 48.0));
          if (avatarInitialLabel != null) {
            avatarInitialLabel.setVisible(false);
          }
          setLabelMessage(profileMessageLabel, "Đã cập nhật ảnh đại diện.", false);
        } else {
          setLabelMessage(
              profileMessageLabel,
              "Không thể đọc tệp ảnh (hỗ trợ PNG, JPG, JPEG, GIF, BMP).",
              true);
        }
      } catch (IllegalArgumentException e) {
        setLabelMessage(profileMessageLabel, "Đường dẫn ảnh không hợp lệ.", true);
      }
    });
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ họ tên và email rồi cập nhật vào ClientModel.
   * Lý do: Ngăn lưu thông tin rỗng hoặc email sai định dạng trên màn hình Hồ sơ.
   * Triển khai: Gọi validateProfileUpdate(...), cập nhật ClientModel và làm mới giao diện.
   */
  @FXML
  public void handleSaveProfile() {
    String fullName = fullNameField != null ? fullNameField.getText().trim() : "";
    String email = emailField != null ? emailField.getText().trim() : "";

    String error = validateProfileUpdate(fullName, email);
    if (error != null) {
      setLabelMessage(profileMessageLabel, error, true);
      return;
    }

    ClientModel model = ClientModel.getInstance();
    model.setFullName(fullName);
    model.setEmail(email);
    renderUserSummary();
    setLabelMessage(profileMessageLabel, "Đã lưu thay đổi thông tin cá nhân.", false);
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ họ tên và email khi cập nhật hồ sơ cá nhân.
   * Lý do: Tách hàm kiểm tra thuần để tái sử dụng và viết unit test độc lập.
   * Triển khai: Kiểm tra fullName không rỗng và email hợp lệ theo RegisterController.isValidEmail().
   */
  public static String validateProfileUpdate(String fullName, String email) {
    if (fullName == null || fullName.isBlank()) {
      return "Họ và tên không được để trống!";
    }
    if (!RegisterController.isValidEmail(email)) {
      return "Email không đúng định dạng (VD: ten@gmail.com)!";
    }
    return null;
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ và gửi yêu cầu UPDATE_PASSWORD bất đồng bộ lên Server.
   * Lý do: Cho phép người dùng đổi mật khẩu an toàn mà không làm treo giao diện JavaFX.
   * Triển khai: Gọi validatePasswordChange(...), khóa nút tạm thời và gửi payload JSON trên luồng nền.
   */
  @FXML
  public void handleChangePassword() {
    String oldPass = oldPasswordField != null ? oldPasswordField.getText() : "";
    String newPass = newPasswordField != null ? newPasswordField.getText() : "";
    String confirmPass = confirmPasswordField != null ? confirmPasswordField.getText() : "";

    String error = validatePasswordChange(oldPass, newPass, confirmPass);
    if (error != null) {
      setLabelMessage(passwordMessageLabel, error, true);
      return;
    }

    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(passwordMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }

    setButtonDisabled(changePasswordButton, true);
    setLabelMessage(passwordMessageLabel, "Đang gửi yêu cầu đổi mật khẩu...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("oldPassword", oldPass);
        payload.put("newPassword", newPass);

        Response res = model.sendAndWait(ActionType.UPDATE_PASSWORD.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(passwordMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(passwordMessageLabel, "Đổi mật khẩu thành công!", false);
          Platform.runLater(() -> {
            if (oldPasswordField != null) {
              oldPasswordField.clear();
            }
            if (newPasswordField != null) {
              newPasswordField.clear();
            }
            if (confirmPasswordField != null) {
              confirmPasswordField.clear();
            }
          });
        } else {
          String err = res.getMessage();
          setLabelMessage(
              passwordMessageLabel,
              err != null && !err.isBlank() ? err : "Đổi mật khẩu không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(passwordMessageLabel, "Thao tác đổi mật khẩu bị gián đoạn.", true);
      } finally {
        setButtonDisabled(changePasswordButton, false);
      }
    }, "client-change-password");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ mật khẩu cũ, mật khẩu mới (>= 6 ký tự) và xác nhận mật khẩu.
   * Lý do: Tách hàm kiểm tra thuần giúp tái sử dụng và dễ viết unit test.
   * Triển khai: Kiểm tra mật khẩu cũ không rỗng, mật khẩu mới >= 6 ký tự, khác mật khẩu cũ và khớp xác nhận.
   */
  public static String validatePasswordChange(String oldPass, String newPass, String confirmPass) {
    if (oldPass == null || oldPass.isEmpty()) {
      return "Vui lòng nhập mật khẩu hiện tại!";
    }
    if (newPass == null || newPass.length() < 6) {
      return "Mật khẩu mới phải có ít nhất 6 ký tự!";
    }
    if (newPass.equals(oldPass)) {
      return "Mật khẩu mới phải khác mật khẩu hiện tại!";
    }
    if (!newPass.equals(confirmPass)) {
      return "Xác nhận mật khẩu mới không trùng khớp!";
    }
    return null;
  }

  /**
   * Mục tiêu: Kiểm tra số tiền nạp hợp lệ (> 0) và gửi yêu cầu TOP_UP bất đồng bộ lên Server.
   * Lý do: Cho phép người dùng nạp thêm tiền vào ví và cập nhật số dư ngay lập tức.
   * Triển khai: Parse số tiền bằng MoneyInputFormatter, gửi TOP_UP qua ClientModel và đồng bộ số dư mới.
   */
  @FXML
  public void handleTopUp() {
    String amountText = topUpField != null ? topUpField.getText().trim() : "";
    BigDecimal amount = MoneyInputFormatter.parseAmount(amountText);
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      setLabelMessage(topUpMessageLabel, "Số tiền nạp phải lớn hơn 0!", true);
      return;
    }

    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(topUpMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }

    setButtonDisabled(topUpButton, true);
    setLabelMessage(topUpMessageLabel, "Đang nạp tiền...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("amount", amount);

        Response res = model.sendAndWait(ActionType.TOP_UP.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(topUpMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          if (res.getData() instanceof Map<?, ?> map && map.get("balance") != null) {
            BigDecimal updated = parseBigDecimal(map.get("balance"));
            if (updated != null) {
              model.setBalance(updated);
            }
          } else {
            model.setBalance(model.getBalance().add(amount));
          }
          renderUserSummary();
          setLabelMessage(
              topUpMessageLabel,
              "Nạp thành công " + MoneyInputFormatter.formatCommaVnd(amount) + "!",
              false);
          Platform.runLater(() -> {
            if (topUpField != null) {
              topUpField.clear();
            }
          });
        } else {
          String err = res.getMessage();
          setLabelMessage(
              topUpMessageLabel,
              err != null && !err.isBlank() ? err : "Nạp tiền không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(topUpMessageLabel, "Thao tác nạp tiền bị gián đoạn.", true);
      } finally {
        setButtonDisabled(topUpButton, false);
      }
    }, "client-topup-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Điều hướng quay lại màn hình danh sách các phiên đấu giá.
   * Lý do: Cho phép người dùng trở về sàn đấu giá sau khi xem hoặc cập nhật hồ sơ.
   * Triển khai: Gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    ClientApp.switchScene("auction_list.fxml");
  }

  /**
   * Mục tiêu: Đăng xuất tài khoản hiện tại, thông báo tới Server và xóa toàn bộ phiên cục bộ.
   * Lý do: Đảm bảo an toàn tài khoản khi chuyển người dùng và giải phóng Socket sạch sẽ.
   * Triển khai: Gửi LOGOUT bất đồng bộ trên luồng nền, gọi ClientModel.clearSession() rồi chuyển về login.fxml.
   */
  @FXML
  public void handleLogout() {
    ClientModel model = ClientModel.getInstance();
    Thread worker = new Thread(() -> {
      try {
        if (model.isConnected()) {
          model.sendAndWait(ActionType.LOGOUT.name(), Collections.emptyMap(), 2000L);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        model.clearSession();
        ClientApp.switchScene("login.fxml");
      }
    }, "client-logout-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Khóa hoặc mở lại Button an toàn trên JavaFX Application Thread. */
  private void setButtonDisabled(Button button, boolean disabled) {
    Platform.runLater(() -> {
      if (button != null) {
        button.setDisable(disabled);
      }
    });
  }

  /**
   * Mục tiêu: Hiển thị thông báo lỗi hoặc thành công lên một Label chỉ định an toàn đa luồng.
   * Lý do: Tái sử dụng cho cả 3 khung (Nạp tiền, Sửa thông tin, Đổi mật khẩu).
   * Triển khai: Đổi styleClass text-error/text-success và cập nhật text trên JavaFX Application Thread.
   */
  protected void setLabelMessage(Label target, String message, boolean isError) {
    Platform.runLater(() -> {
      if (target == null) {
        return;
      }
      target.getStyleClass().removeAll("text-error", "text-success");
      target.getStyleClass().add(isError ? "text-error" : "text-success");
      target.setText(message != null ? message : "");
    });
  }
}
