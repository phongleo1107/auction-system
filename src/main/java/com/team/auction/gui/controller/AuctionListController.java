package com.team.auction.gui.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/**
 * Mục đích: Điều khiển tương tác trên màn hình Danh sách phiên đấu giá (auction_list.fxml).
 * Lý do: Cung cấp giao diện để người dùng xem các phiên đấu giá và thực hiện thao tác đặt giá realtime.
 * Triển khai: Quản lý danh sách phiên trên ListView, validate giá đặt là số dương và gửi lệnh đặt giá.
 */
public class AuctionListController {

  @FXML private ListView<String> auctionListView;
  @FXML private TextField bidAmountField;
  @FXML private Label statusLabel;

  public AuctionListController() {}

  /**
   * Phương thức khởi tạo, tự động được JavaFX gọi sau khi nạp xong FXML.
   */
  @FXML
  public void initialize() {
    loadAuctionData();
  }

  /** Nạp danh sách các phiên đấu giá mẫu vào ListView. */
  private void loadAuctionData() {
    ObservableList<String> auctions =
        FXCollections.observableArrayList(
            "iPhone 15 Pro Max (Electronics) - Giá hiện tại: 25.000.000 VNĐ",
            "Tranh sơn mài Hoa Sen (Art) - Giá hiện tại: 12.000.000 VNĐ",
            "Xe máy Honda SH 150i (Vehicle) - Giá hiện tại: 80.000.000 VNĐ",
            "MacBook Pro M3 (Electronics) - Giá hiện tại: 45.000.000 VNĐ"
        );
    if (auctionListView != null) {
      auctionListView.setItems(auctions);
    }
  }

  /**
   * Mục đích: Xử lý sự kiện khi người dùng nhấn nút Đặt giá.
   * Lý do: Kiểm tra hợp lệ số tiền đặt giá và hiển thị thông báo kết quả.
   */
  @FXML
  public void handlePlaceBid() {
    String selectedItem = auctionListView != null ? auctionListView.getSelectionModel().getSelectedItem() : null;

    if (selectedItem == null) {
      setStatus("Vui lòng chọn một phiên đấu giá trong danh sách!", true);
      return;
    }

    String bidText = bidAmountField != null ? bidAmountField.getText().trim() : "";

    if (bidText.isEmpty()) {
      setStatus("Vui lòng nhập số tiền muốn đặt giá!", true);
      return;
    }

    try {
      double amount = Double.parseDouble(bidText);
      if (amount <= 0) {
        setStatus("Số tiền đặt giá phải lớn hơn 0!", true);
        return;
      }

      setStatus(
          String.format("Đặt giá thành công %,.0f VNĐ cho: %s", amount, selectedItem),
          false
      );
      if (bidAmountField != null) {
        bidAmountField.clear();
      }

    } catch (NumberFormatException e) {
      setStatus("Số tiền không hợp lệ! Vui lòng chỉ nhập số.", true);
    }
  }

  /**
   * Mục đích: Làm mới danh sách các phiên đấu giá.
   */
  @FXML
  public void refreshAuctions() {
    loadAuctionData();
    setStatus("Đã làm mới danh sách phiên đấu giá thành công.", false);
  }

  /**
   * Mục đích: Cập nhật thông điệp thông báo trạng thái hoặc lỗi trên giao diện.
   */
  public void setStatus(String message, boolean isError) {
    if (statusLabel != null) {
      if (isError) {
        statusLabel.setStyle("-fx-text-fill: red; -fx-font-style: italic;");
      } else {
        statusLabel.setStyle("-fx-text-fill: green; -fx-font-style: italic;");
      }
      statusLabel.setText("Trạng thái: " + message);
    }
  }
}
