package com.team.auction.gui.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

public class AuctionListController {

  // Khai báo các trường @FXML tương ứng với fx:id trong auction_list.fxml
  @FXML
  private ListView<String> auctionListView;

  @FXML
  private TextField bidAmountField;

  @FXML
  private Label statusLabel;
  
  @FXML
  public void initialize() {
    auctionListView.getItems().addAll(
            "Phiên #1001: Máy ảnh Leica M3 - Giá hiện tại: 12.000.000 VNĐ",
            "Phiên #1002: Tiền cổ - Giá hiện tại: 3.500.000 VNĐ",
            "Phiên #1003: Collectible Drone - Giá hiện tại: 110.000.000 VNĐ"
    );
  }

  /**
   * Cài đặt xử lý sự kiện đặt giá handlePlaceBid()
   */
  @FXML
  private void handlePlaceBid() {
    String input = bidAmountField.getText();

    // 1. Kiểm tra bidAmountField không được để trống
    if (input == null || input.trim().isEmpty()) {
      statusLabel.setText("Lỗi: Vui lòng nhập số tiền đặt giá!");
      return;
    }

    try {
      // 2. Chuyển đổi chuỗi sang số bằng Double.parseDouble(...) trong khối try-catch
      double amount = Double.parseDouble(input.trim());

      // 3. Kiểm tra số tiền phải dương (amount > 0)
      if (amount <= 0) {
        statusLabel.setText("Lỗi: Số tiền đặt giá phải lớn hơn 0!");
      } else {
        statusLabel.setText(String.format("Đặt giá thành công: %,.0f VNĐ", amount));
        bidAmountField.clear(); // Xóa dữ liệu cũ trong ô nhập
      }

    } catch (NumberFormatException e) {

      statusLabel.setText("Lỗi: Giá đặt phải là chữ số hợp lệ!");
    }
  }

  @FXML
  private void refreshAuctions() {
    statusLabel.setText("Đã làm mới danh sách phiên đấu giá.");
  }
}