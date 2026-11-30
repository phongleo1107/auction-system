package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển Bảng điều khiển Người bán (seller_dashboard.fxml).
 * Lý do: Cho phép người dùng tạo sản phẩm mới, tạo phiên đấu giá và đóng phiên của mình.
 * Triển khai: TODO gọi CREATE_ITEM, MY_ITEMS, CREATE_AUCTION, MY_AUCTIONS, CLOSE_MY_AUCTION.
 */
public class SellerDashboardController {

  /** Gửi yêu cầu tạo sản phẩm đấu giá mới lên Server. */
  @FXML
  public void handleCreateItem() {
    throw new UnsupportedOperationException("TODO: Tạo sản phẩm mới qua ClientModel");
  }

  /** Gửi yêu cầu tạo phiên đấu giá mới lên Server. */
  @FXML
  public void handleCreateAuction() {
    throw new UnsupportedOperationException("TODO: Tạo phiên đấu giá mới qua ClientModel");
  }

  /** Điều hướng quay lại màn hình danh sách phiên đấu giá. */
  @FXML
  public void goBack() {
    throw new UnsupportedOperationException("TODO: Quay lại auction_list.fxml");
  }
}
