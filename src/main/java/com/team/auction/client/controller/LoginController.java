package com.team.auction.client.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Mục tiêu: Điều khiển màn hình Đăng nhập (login.fxml).
 * Lý do: Xác thực tài khoản qua ClientModel và điều hướng sang danh sách phiên đấu giá.
 * Triển khai: TODO kết nối LOGIN qua ClientModel trên thread riêng và cập nhật UI bằng Platform.runLater.
 */
public class LoginController {

  @FXML private TextField usernameField;
  @FXML private PasswordField passwordField;
  @FXML private Label messageLabel;

  /** Xử lý sự kiện đăng nhập và gửi yêu cầu LOGIN lên Server. */
  @FXML
  public void handleLogin() {
    throw new UnsupportedOperationException("TODO: Gửi request LOGIN qua ClientModel");
  }

  /** Chuyển sang màn hình đăng ký tài khoản mới. */
  @FXML
  public void goToRegister() {
    throw new UnsupportedOperationException("TODO: Chuyển sang màn hình register.fxml");
  }
}
