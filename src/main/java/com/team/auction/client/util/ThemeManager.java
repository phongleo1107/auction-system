package com.team.auction.client.util;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;

/**
 * Mục tiêu: Quản lý tập trung chế độ giao diện Sáng / Tối (Light / Dark Mode) cho toàn bộ ứng dụng Client JavaFX.
 * Lý do: Giữ trạng thái sáng/tối xuyên suốt khi chuyển giữa 7 màn hình FXML mà không phải nạp lại tệp CSS.
 * Triển khai: Gắn hoặc gỡ lớp CSS "dark-mode" trên root của Scene hiện tại và đồng bộ nhãn nút chuyển đổi.
 */
public final class ThemeManager {

  public static final String DARK_STYLE_CLASS = "dark-mode";
  public static final String LABEL_SWITCH_TO_DARK = "🌙 Tối";
  public static final String LABEL_SWITCH_TO_LIGHT = "☀ Sáng";

  private static volatile boolean darkMode;

  /** Ngăn khởi tạo trực tiếp lớp tiện ích tĩnh ThemeManager. */
  private ThemeManager() {}

  /** Kiểm tra ứng dụng hiện có đang ở chế độ tối (Dark Mode) hay không. */
  public static boolean isDarkMode() {
    return darkMode;
  }

  /** Thiết lập trực tiếp trạng thái chế độ tối (hữu ích cho khởi tạo và kiểm thử). */
  public static void setDarkMode(boolean enabled) {
    darkMode = enabled;
  }

  /**
   * Mục tiêu: Đảo trạng thái Sáng <-> Tối và áp dụng ngay lên Scene hiện tại cùng nút bấm.
   * Lý do: Cho phép người dùng chuyển giao diện tức thì chỉ bằng 1 lần nhấn ở bất kỳ màn hình nào.
   * Triển khai: Đảo cờ darkMode, gọi applyTheme(scene) và updateToggleButton(button).
   */
  public static boolean toggle(Scene scene, ButtonBase button) {
    darkMode = !darkMode;
    applyTheme(scene);
    updateToggleButton(button);
    return darkMode;
  }

  /**
   * Mục tiêu: Áp dụng chế độ Sáng hoặc Tối hiện tại lên Scene được truyền vào.
   * Lý do: Đảm bảo khi chuyển cảnh qua ClientApp.switchScene(...), màn hình mới giữ nguyên chế độ người dùng đã chọn.
   * Triển khai: Thêm hoặc xóa lớp CSS "dark-mode" trên Scene.getRoot().
   */
  public static void applyTheme(Scene scene) {
    if (scene == null) {
      return;
    }
    applyTheme(scene.getRoot());
  }

  /** Áp dụng lớp CSS "dark-mode" lên nút gốc Parent của giao diện. */
  public static void applyTheme(Parent root) {
    if (root == null) {
      return;
    }
    if (darkMode) {
      if (!root.getStyleClass().contains(DARK_STYLE_CLASS)) {
        root.getStyleClass().add(DARK_STYLE_CLASS);
      }
    } else {
      root.getStyleClass().remove(DARK_STYLE_CLASS);
    }
  }

  /** Cập nhật nhãn hiển thị trên nút chuyển Sáng/Tối theo trạng thái hiện tại. */
  public static void updateToggleButton(ButtonBase button) {
    if (button != null) {
      button.setText(getToggleButtonLabel());
    }
  }

  /** Trả về nhãn gợi ý chuyển đổi phù hợp với trạng thái giao diện hiện tại. */
  public static String getToggleButtonLabel() {
    return darkMode ? LABEL_SWITCH_TO_LIGHT : LABEL_SWITCH_TO_DARK;
  }
}
