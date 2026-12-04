package com.team.auction.client.util;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

/**
 * Mục tiêu: Hỗ trợ ẩn/hiện mật khẩu trên các form Đăng nhập, Đăng ký và Đổi mật khẩu.
 * Lý do: Cải thiện trải nghiệm người dùng khi nhập mật khẩu mà vẫn đảm bảo đồng bộ dữ liệu.
 * Triển khai: Bind hai chiều textProperty giữa PasswordField và TextField theo trạng thái ToggleButton.
 */
public final class PasswordToggle {

  private static final String ICON_SHOW = "👁";
  private static final String ICON_HIDE = "🙈";

  /** Ngăn khởi tạo lớp tiện ích PasswordToggle. */
  private PasswordToggle() {}

  /**
   * Mục tiêu: Đồng bộ hiển thị mật khẩu giữa PasswordField, TextField và ToggleButton.
   * Lý do: Cho phép người dùng chuyển đổi giữa chế độ che ký tự và hiện ký tự rõ ràng.
   * Triển khai: Bind textProperty hai chiều, ẩn TextField ban đầu và lắng nghe selectedProperty của ToggleButton.
   */
  public static void bind(PasswordField hidden, TextField visible, ToggleButton toggle) {
    if (hidden == null || visible == null || toggle == null) {
      return;
    }

    visible.textProperty().bindBidirectional(hidden.textProperty());

    // Trạng thái mặc định: ẩn TextField, hiện PasswordField
    visible.setVisible(false);
    visible.setManaged(false);
    hidden.setVisible(true);
    hidden.setManaged(true);
    toggle.setSelected(false);
    toggle.setText(ICON_SHOW);

    toggle.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
      boolean showPlain = Boolean.TRUE.equals(isSelected);
      visible.setVisible(showPlain);
      visible.setManaged(showPlain);
      hidden.setVisible(!showPlain);
      hidden.setManaged(!showPlain);
      toggle.setText(showPlain ? ICON_HIDE : ICON_SHOW);

      if (showPlain) {
        visible.requestFocus();
        visible.positionCaret(visible.getText().length());
      } else {
        hidden.requestFocus();
        hidden.positionCaret(hidden.getText().length());
      }
    });
  }
}
