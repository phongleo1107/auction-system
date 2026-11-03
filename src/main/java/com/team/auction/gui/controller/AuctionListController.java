package com.team.auction.gui.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/** Controller điều khiển màn hình danh sách và đặt giá phiên đấu giá. */
public class AuctionListController {

  @FXML private ListView<String> auctionListView;
  @FXML private TextField bidAmountField;
  @FXML private Label statusLabel;

  /**
   * Phương thức khởi tạo, tự động được JavaFX gọi sau khi nạp xong FXML.
   * Dùng để nạp danh sách dữ liệu mẫu ban đầu vào ListView.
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
    auctionListView.setItems(auctions);
  }

  /** Xử lý khi người dùng nhấn nút 'Đặt giá'. */
  @FXML
  public void handlePlaceBid() {
    String selectedItem = auctionListView.getSelectionModel().getSelectedItem();

    // 1. Kiểm tra đã chọn phiên đấu giá chưa
    if (selectedItem == null) {
      setStatus("Vui lòng chọn một phiên đấu giá trong danh sách!", true);
      return;
    }

    String bidText = bidAmountField.getText().trim();

    // 2. Kiểm tra ô nhập tiền có bị để trống không
    if (bidText.isEmpty()) {
      setStatus("Vui lòng nhập số tiền muốn đặt giá!", true);
      return;
    }

    // 3. Kiểm tra số tiền có phải là số hợp lệ và lớn hơn 0
    try {
      double amount = Double.parseDouble(bidText);
      if (amount <= 0) {
        setStatus("Số tiền đặt giá phải lớn hơn 0!", true);
        return;
      }

      // Đặt giá hợp lệ (báo thành công và xoá ô nhập)
      setStatus(
          String.format("Đặt giá thành công %,.0f VNĐ cho: %s", amount, selectedItem),
          false
      );
      bidAmountField.clear();

    } catch (NumberFormatException e) {
      setStatus("Số tiền không hợp lệ! Vui lòng chỉ nhập số.", true);
    }
  }

  /** Xử lý khi người dùng nhấn nút 'Làm mới'. */
  @FXML
  public void refreshAuctions() {
    loadAuctionData();
    setStatus("Đã làm mới danh sách phiên đấu giá thành công.", false);
  }

  /**
   * Đổi màu và cập nhật nội dung cho thanh trạng thái.
   *
   * @param message nội dung thông báo
   * @param isError true nếu là lỗi (chữ đỏ), false nếu thành công (chữ xanh)
   */
  private void setStatus(String message, boolean isError) {
    if (isError) {
      statusLabel.setStyle("-fx-text-fill: red; -fx-font-style: italic;");
    } else {
      statusLabel.setStyle("-fx-text-fill: green; -fx-font-style: italic;");
    }
    statusLabel.setText("Trạng thái: " + message);
  }
}
