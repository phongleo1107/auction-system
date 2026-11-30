package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển màn hình Hồ sơ cá nhân (profile.fxml).
 * Lý do: Hiển thị thông tin tài khoản, số dư, doanh thu, đổi mật khẩu và nạp tiền.
 * Triển khai: TODO gọi GET_PROFILE, UPDATE_PASSWORD và TOP_UP qua ClientModel.
 */
public class ProfileController {

  /** Gửi yêu cầu đổi mật khẩu tài khoản lên Server. */
  @FXML
  public void handleChangePassword() {
    throw new UnsupportedOperationException("TODO: Gửi request UPDATE_PASSWORD");
  }

  /** Gửi yêu cầu nạp tiền vào tài khoản lên Server. */
  @FXML
  public void handleTopUp() {
    throw new UnsupportedOperationException("TODO: Gửi request TOP_UP");
  }

  /** Điều hướng quay lại màn hình danh sách phiên đấu giá. */
  @FXML
  public void goBack() {
    throw new UnsupportedOperationException("TODO: Quay lại auction_list.fxml");
  }
}
