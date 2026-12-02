package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.PasswordToggle;
import java.io.File;
import java.util.Locale;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;

/**
 * Mục tiêu: Điều khiển màn hình Hồ sơ cá nhân (profile.fxml) theo mô hình MVC phía Client.
 * Lý do: Hiển thị thông tin tài khoản (họ tên, vai trò, số dư, doanh thu) và quản lý thao tác cá nhân.
 * Triển khai: Nạp dữ liệu từ ClientModel lên giao diện qua Platform.runLater và gắn MoneyInputFormatter.
 */
public class ProfileController {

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
  @FXML private Label passwordMessageLabel;

  /**
   * Mục tiêu: Khởi tạo màn hình Hồ sơ cá nhân sau khi FXML được nạp.
   * Lý do: Gắn bộ định dạng tiền cho ô nạp tiền và hiển thị ngay thông tin user hiện có trong ClientModel.
   * Triển khai: Gọi MoneyInputFormatter.attach(topUpField) và renderUserSummary().
   */
  @FXML
  public void initialize() {
    MoneyInputFormatter.attach(topUpField);
    PasswordToggle.bind(oldPasswordField, oldPasswordVisibleField, toggleOldPasswordButton);
    PasswordToggle.bind(newPasswordField, newPasswordVisibleField, toggleNewPasswordButton);
    PasswordToggle.bind(confirmPasswordField, confirmPasswordVisibleField, toggleConfirmPasswordButton);
    renderUserSummary();
    applyAvatarImage(ClientModel.getInstance().getAvatarPath());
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
    chooser.getExtensionFilters().add(
        new FileChooser.ExtensionFilter("Ảnh (*.png, *.jpg, *.jpeg, *.gif)", "*.png", "*.jpg", "*.jpeg", "*.gif"));

    File selected = chooser.showOpenDialog(ClientApp.getPrimaryStage());
    if (selected != null && selected.exists()) {
      String uri = selected.toURI().toString();
      ClientModel.getInstance().setAvatarPath(uri);
      applyAvatarImage(uri);
      setLabelMessage(profileMessageLabel, "Đã cập nhật ảnh đại diện.", false);
    }
  }

  /**
   * Mục tiêu: Nạp ảnh đại diện từ URI/đường dẫn lên ImageView và cắt bo tròn.
   * Lý do: Giữ ảnh đại diện gọn đẹp đồng nhất với thiết kế vòng tròn 96x96px.
   * Triển khai: Kiểm tra đường dẫn hợp lệ, tạo đối tượng Image và gắn Circle clip bán kính 48px.
   */
  private void applyAvatarImage(String imageUri) {
    if (imageUri == null || imageUri.isBlank() || avatarImageView == null) {
      return;
    }
    Platform.runLater(() -> {
      try {
        Image img = new Image(imageUri, 96, 96, false, true);
        if (!img.isError()) {
          avatarImageView.setImage(img);
          avatarImageView.setClip(new Circle(48, 48, 48));
          if (avatarInitialLabel != null) {
            avatarInitialLabel.setVisible(false);
          }
        }
      } catch (IllegalArgumentException ignored) {
        // Giữ nguyên chữ cái viết tắt mặc định nếu đường dẫn ảnh không hợp lệ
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
   * Mục tiêu: Kiểm tra dữ liệu nhập trên form Đổi mật khẩu trước khi gửi lên Server.
   * Lý do: Ngăn gửi mật khẩu mới dưới 6 ký tự hoặc xác nhận không trùng khớp.
   * Triển khai: Gọi validatePasswordChange(...) và hiển thị thông báo trên passwordMessageLabel.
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
    setLabelMessage(passwordMessageLabel, "Đang gửi yêu cầu đổi mật khẩu...", false);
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

  /** Gửi yêu cầu nạp tiền vào tài khoản lên Server. */
  @FXML
  public void handleTopUp() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Điều hướng quay lại màn hình danh sách phiên đấu giá. */
  @FXML
  public void goBack() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Đăng xuất tài khoản và xóa phiên đăng nhập hiện tại. */
  @FXML
  public void handleLogout() {
    // Sẽ hoàn thiện ở bước kế tiếp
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
