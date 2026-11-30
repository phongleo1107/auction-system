package com.team.auction.client.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/**
 * Mục tiêu: Điều khiển màn hình Danh sách phiên đấu giá (auction_list.fxml).
 * Lý do: Hiển thị danh sách phiên từ Server, hỗ trợ tìm kiếm/lọc và điều hướng theo vai trò.
 * Triển khai: TODO thay dữ liệu mẫu bằng LIST_AUCTIONS từ ClientModel và ẩn/hiện nút Quản trị theo Role.
 */
public class AuctionListController {

  @FXML private ListView<String> auctionListView;
  @FXML private TextField bidAmountField;
  @FXML private Label statusLabel;

  /** Khởi tạo dữ liệu ban đầu khi nạp màn hình danh sách đấu giá. */
  @FXML
  public void initialize() {
    // TODO: Gọi LIST_AUCTIONS từ Server qua ClientModel.
  }

  /** Làm mới danh sách phiên đấu giá từ Server. */
  @FXML
  public void refreshAuctions() {
    throw new UnsupportedOperationException("TODO: Tải lại danh sách phiên từ Server");
  }

  /** Mở phòng đấu giá chi tiết cho phiên đang được chọn. */
  @FXML
  public void handlePlaceBid() {
    throw new UnsupportedOperationException("TODO: Mở phòng đấu giá bidding.fxml cho phiên được chọn");
  }
}
