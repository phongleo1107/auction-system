package com.team.auction.client.controller;

import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import java.util.Locale;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.ImageView;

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
    renderUserSummary();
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

  /** Xử lý chọn và đổi ảnh đại diện cho tài khoản. */
  @FXML
  public void handleChangeAvatar() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Xử lý lưu thông tin họ tên và email cá nhân. */
  @FXML
  public void handleSaveProfile() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /** Gửi yêu cầu đổi mật khẩu tài khoản lên Server. */
  @FXML
  public void handleChangePassword() {
    // Sẽ hoàn thiện ở bước kế tiếp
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
