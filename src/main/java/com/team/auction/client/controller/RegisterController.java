package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển màn hình Đăng ký tài khoản mới (register.fxml).
 * Lý do: Cho phép người dùng tạo tài khoản với email hợp lệ, mật khẩu >= 6 ký tự và số dư ban đầu.
 * Triển khai: TODO validate form và gửi REGISTER qua ClientModel.
 */
public class RegisterController {

  /** Kiểm tra dữ liệu nhập và gửi yêu cầu REGISTER lên Server. */
  @FXML
  public void handleRegister() {
    throw new UnsupportedOperationException("TODO: Validate và gửi request REGISTER qua ClientModel");
  }

  /** Chuyển quay lại màn hình đăng nhập. */
  @FXML
  public void goToLogin() {
    throw new UnsupportedOperationException("TODO: Quay lại login.fxml");
  }
}
