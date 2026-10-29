package com.team.auction.gui.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;

/**
 * Mục đích: Điều khiển tương tác trên màn hình Danh sách phiên đấu giá (auction_list.fxml).
 * Lý do: Cung cấp giao diện để người dùng xem các phiên đấu giá và thực hiện thao tác đặt giá realtime.
 * Triển khai: Quản lý danh sách phiên trên ListView/TableView, validate giá đặt là số dương và gửi lệnh đặt giá.
 */
public class AuctionListController {

  @FXML
  private ListView<String> auctionListView;

  @FXML
  private TextField bidAmountField;

  @FXML
  private Label statusLabel;

  /**
   * Mục đích: Khởi tạo controller danh sách đấu giá.
   * Lý do: Được FXMLLoader gọi tự động khi khởi tạo controller.
   * Triển khai: Constructor mặc định.
   */
  public AuctionListController() {}

  /**
   * Mục đích: Xử lý sự kiện khi người dùng nhấn nút Đặt giá.
   * Lý do: Kiểm tra hợp lệ số tiền đặt giá và gửi giao dịch đặt giá lên Server.
   * Triển khai: Parse chuỗi sang số thực, kiểm tra > 0; ném lỗi nếu không hợp lệ hoặc gửi lệnh đặt giá.
   */
  @FXML
  public void handlePlaceBid() {
    String input = bidAmountField != null ? bidAmountField.getText().trim() : "";
    if (input.isEmpty()) {
      setStatus("Vui lòng nhập số tiền muốn đặt giá!", true);
      return;
    }

    try {
      double amount = Double.parseDouble(input);
      if (amount <= 0) {
        setStatus("Số tiền đặt giá phải là số dương lớn hơn 0!", true);
        return;
      }
      setStatus("Đang gửi lệnh đặt giá: " + amount, false);
      // TODO: Gửi Request PLACE_BID lên Server qua ServerConnection
    } catch (NumberFormatException e) {
      setStatus("Số tiền nhập vào không hợp lệ! Vui lòng chỉ nhập số.", true);
    }
  }

  /**
   * Mục đích: Cập nhật thông điệp thông báo trạng thái hoặc lỗi trên giao diện.
   * Lý do: Phản hồi kết quả thao tác cho người dùng biết ngay trên giao diện.
   * Triển khai: Thiết lập nội dung cho statusLabel và đổi màu sắc phù hợp.
   */
  public void setStatus(String message, boolean isError) {
    if (statusLabel != null) {
      statusLabel.setText(message);
      statusLabel.setStyle(isError ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }
  }

  /**
   * Mục đích: Làm mới danh sách các phiên đấu giá.
   * Lý do: Cập nhật thông tin mới nhất từ Server khi có broadcast hoặc khi người dùng yêu cầu làm mới.
   * Triển khai: Xóa danh sách cũ và nạp lại các chuỗi/đối tượng phiên vào auctionListView.
   */
  public void refreshAuctions() {
    // TODO: Gửi Request GET_AUCTIONS lên Server và cập nhật vào auctionListView
  }
}
