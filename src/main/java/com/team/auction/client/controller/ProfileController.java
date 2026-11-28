package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển màn hình Hồ sơ cá nhân (profile.fxml).
 * Lý do: Hiển thị thông tin tài khoản, số dư, doanh thu, đổi mật khẩu và nạp tiền.
 * Triển khai: TODO gọi GET_PROFILE, UPDATE_PASSWORD và TOP_UP qua ClientModel.
 */
public class ProfileController {

  @FXML
  public void handleChangePassword() {
    throw new UnsupportedOperationException("TODO: Gửi request UPDATE_PASSWORD");
  }

  @FXML
  public void handleTopUp() {
    throw new UnsupportedOperationException("TODO: Gửi request TOP_UP");
  }

  @FXML
  public void goBack() {
    throw new UnsupportedOperationException("TODO: Quay lại auction_list.fxml");
  }
}
