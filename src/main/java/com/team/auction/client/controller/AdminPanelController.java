package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển Bảng điều khiển Quản trị viên (admin_panel.fxml).
 * Lý do: Hỗ trợ Admin quản lý người dùng (khóa/mở khóa) và đóng cưỡng bức phiên đấu giá.
 * Triển khai: TODO gọi LIST_USERS, BAN_USER, UNBAN_USER, LIST_AUCTIONS và ADMIN_CLOSE_AUCTION.
 */
public class AdminPanelController {

  @FXML
  public void handleRefreshUsers() {
    throw new UnsupportedOperationException("TODO: Tải danh sách người dùng cho Admin");
  }

  @FXML
  public void handleRefreshAuctions() {
    throw new UnsupportedOperationException("TODO: Tải danh sách phiên đấu giá cho Admin");
  }

  @FXML
  public void goBack() {
    throw new UnsupportedOperationException("TODO: Quay lại auction_list.fxml");
  }
}
