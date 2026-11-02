package com.team.auction.gui.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Controller cho màn hình đăng nhập. */
public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private Label messageLabel;

  /** Xử lý thao tác đăng nhập khi người dùng nhấn nút. */
  @FXML
  public void handleLogin() {
    String username = usernameField.getText().trim();
    String password = passwordField.getText().trim();
    
    if (username.isEmpty() || password.isEmpty()) {
      setMessage("Vui lòng điền đủ thông tin!", true);
    } else {
      setMessage("Sẵn sàng đăng nhập! (Tài khoản: " + username + ")", false);
    }
  }

  /**
   * Đổi style màu chữ thông báo: đỏ nếu lỗi, xanh nếu thành công.
   *
   * @param msg nội dung thông báo
   * @param isError true nếu là lỗi, false nếu thành công
   */
  private void setMessage(String msg, boolean isError) {
    if (isError) {
      messageLabel.setStyle("-fx-text-fill: red;");
    } else {
      messageLabel.setStyle("-fx-text-fill: green;");
    }
    messageLabel.setText(msg);
  }
}
