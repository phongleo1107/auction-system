package com.team.auction.gui.controller;

import com.team.auction.exception.AuthenticationException;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Controller cho màn hình đăng nhập. */
public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private Label messageLabel;

  /** Xử lý thao tác đăng nhập khi bấm nút. */
  @FXML
  public void login() {
    String username = usernameField.getText().trim();
    String password = passwordField.getText().trim();

    try {
      // Kiểm tra không được để trống
      if (username.isEmpty()) {
        throw new AuthenticationException("Vui lòng nhập tên đăng nhập");
      }
      if (password.isEmpty()) {
        throw new AuthenticationException("Vui lòng nhập mật khẩu");
      }
      if (password.length() < 6) {
        throw new AuthenticationException("Mật khẩu phải có ít nhất 6 ký tự");
      }

      // Validation OK - hiện thông báo thành công (tạm thời, chưa nối server)
      messageLabel.setStyle("-fx-text-fill: green;");
      messageLabel.setText("Đăng nhập thành công! (username: " + username + ")");

    } catch (AuthenticationException e) {
      messageLabel.setStyle("-fx-text-fill: red;");
      messageLabel.setText(e.getMessage());
    }
  }
}
