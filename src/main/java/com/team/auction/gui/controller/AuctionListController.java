package com.team.auction.gui.controller;

import javafx.fxml.FXML;

/**
 * Mục đích: Điều khiển tương tác trên màn hình Danh sách phiên đấu giá (auction_list.fxml).
 * Lý do: Cung cấp giao diện để người dùng xem các phiên đấu giá và thực hiện thao tác đặt giá realtime.
 * Triển khai: Quản lý danh sách phiên trên ListView/TableView, validate giá đặt là số dương và gửi lệnh đặt giá.
 */
public class AuctionListController {

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thành phần @FXML tương ứng với auction_list.fxml:
  // - @FXML private ListView<String> auctionListView;
  // - @FXML private TextField bidAmountField;
  // - @FXML private Label statusLabel;
  // =========================================================================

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
    // TODO: Sinh viên tự cài đặt:
    // 1. Kiểm tra bidAmountField không để trống
    // 2. Double.parseDouble(input), bắt NumberFormatException nếu nhập sai định dạng
    // 3. Kiểm tra số tiền phải > 0
    // 4. Cập nhật thông báo lên statusLabel
    throw new UnsupportedOperationException("TODO: Cài đặt handlePlaceBid()");
  }

  /**
   * Mục đích: Cập nhật thông điệp thông báo trạng thái hoặc lỗi trên giao diện.
   * Lý do: Phản hồi kết quả thao tác cho người dùng biết ngay trên giao diện.
   * Triển khai: Thiết lập nội dung cho statusLabel và đổi màu sắc phù hợp.
   */
  public void setStatus(String message, boolean isError) {
    // TODO: Sinh viên gán message vào statusLabel và đổi màu chữ đỏ/xanh
    throw new UnsupportedOperationException("TODO: Cài đặt setStatus()");
  }

  /**
   * Mục đích: Làm mới danh sách các phiên đấu giá.
   * Lý do: Cập nhật thông tin mới nhất từ Server khi có broadcast hoặc khi người dùng yêu cầu làm mới.
   * Triển khai: Xóa danh sách cũ và nạp lại các chuỗi/đối tượng phiên vào auctionListView.
   */
  public void refreshAuctions() {
    // TODO: Sinh viên xóa sạch auctionListView và cập nhật lại danh sách phiên mới
    throw new UnsupportedOperationException("TODO: Cài đặt refreshAuctions()");
  }
}
