package com.team.auction.client.util;

import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

/**
 * Mục tiêu: Hỗ trợ ẩn/hiện mật khẩu trên các form Login và Register.
 * Lý do: Cải thiện trải nghiệm người dùng khi nhập mật khẩu.
 * Triển khai: TODO đồng bộ textProperty giữa PasswordField và TextField theo ToggleButton.
 */
public final class PasswordToggle {

  /** Ngăn khởi tạo lớp tiện ích PasswordToggle. */
  private PasswordToggle() {}

  /** Đồng bộ hiển thị mật khẩu giữa PasswordField, TextField và ToggleButton. */
  public static void bind(PasswordField hidden, TextField visible, ToggleButton toggle) {
    // TODO: Đồng bộ hiển thị mật khẩu khi bật/tắt ToggleButton.
  }
}
