package com.team.auction.gui.controller;

import com.team.auction.gui.ClientSession;
import com.team.auction.model.Auction;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import java.util.List;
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

  /** Nạp danh sách các phiên đấu giá từ Server qua Socket (nếu chưa kết nối thì dùng dữ liệu mẫu). */
  private void loadAuctionData() {
    try {
      if (ClientSession.getConnection().isConnected()) {
        Request request = new Request("GET_AUCTIONS", null);
        Response response = ClientSession.getConnection().sendRequest(request);

        if (response != null && response.isSuccess() && response.getData() instanceof List<?>) {
          List<?> rawList = (List<?>) response.getData();
          ObservableList<String> displayList = FXCollections.observableArrayList();

          for (Object obj : rawList) {
            if (obj instanceof Auction) {
              Auction auc = (Auction) obj;
              String itemName = (auc.getItem() != null) ? auc.getItem().getName() : "Sản phẩm";
              displayList.add(String.format("[%s] %s - Giá hiện tại: %,.0f VNĐ (Trạng thái: %s)",
                  auc.getId(), itemName, auc.getCurrentPrice(), auc.getStatus()));
            }
          }

          if (displayList.isEmpty()) {
            displayList.add("Hiện chưa có phiên đấu giá nào trên hệ thống.");
          }

          if (auctionListView != null) {
            auctionListView.setItems(displayList);
          }
          setStatus("Đã tải dữ liệu mới nhất từ Server.", false);
          return;
        }
      }
    } catch (Exception e) {
      // Nếu có lỗi khi gọi Server, chuyển sang hiển thị dữ liệu mẫu an toàn
    }

    // Dữ liệu mẫu ban đầu khi chưa kết nối Server
    ObservableList<String> auctions =
        FXCollections.observableArrayList(
            "[auc-01] iPhone 15 Pro Max (Electronics) - Giá hiện tại: 25.000.000 VNĐ (Trạng thái: RUNNING)",
            "[auc-02] Tranh sơn mài Hoa Sen (Art) - Giá hiện tại: 12.000.000 VNĐ (Trạng thái: RUNNING)",
            "[auc-03] Xe máy Honda SH 150i (Vehicle) - Giá hiện tại: 80.000.000 VNĐ (Trạng thái: RUNNING)",
            "[auc-04] MacBook Pro M3 (Electronics) - Giá hiện tại: 45.000.000 VNĐ (Trạng thái: RUNNING)"
        );
    if (auctionListView != null) {
      auctionListView.setItems(auctions);
    }
  }

  /**
   * Mục đích: Xử lý sự kiện khi người dùng nhấn nút Đặt giá.
   * Lý do: Kiểm tra hợp lệ số tiền đặt giá, gửi lệnh PLACE_BID qua Socket lên Server và hiển thị thông báo kết quả.
   */
  @FXML
  public void handlePlaceBid() {
    String selectedItem = auctionListView != null ? auctionListView.getSelectionModel().getSelectedItem() : null;

    if (selectedItem == null || selectedItem.startsWith("Hiện chưa có")) {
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

      // Nếu đã kết nối Server, gửi lệnh PLACE_BID thật qua Socket
      if (ClientSession.getConnection().isConnected()) {
        String bidderId = ClientSession.getCurrentUser() != null
            ? ClientSession.getCurrentUser().getId()
            : "b1";

        // Tách mã phiên đấu giá từ chuỗi dạng "[auc-01] ..."
        String auctionId = "auc-01";
        if (selectedItem.contains("[") && selectedItem.contains("]")) {
          auctionId = selectedItem.substring(selectedItem.indexOf("[") + 1, selectedItem.indexOf("]"));
        }

        Request bidRequest = new Request("PLACE_BID", new Object[] { auctionId, bidderId, amount });
        Response bidResponse = ClientSession.getConnection().sendRequest(bidRequest);

        if (bidResponse != null && bidResponse.isSuccess()) {
          setStatus(String.format("Đặt giá thành công %,.0f VNĐ cho: %s", amount, selectedItem), false);
          loadAuctionData(); // Tự động cập nhật lại danh sách giá mới nhất
        } else {
          String errorMsg = bidResponse != null ? bidResponse.getMessage() : "Đặt giá không thành công!";
          setStatus("Lỗi đặt giá: " + errorMsg, true);
        }
      } else {
        // Chế độ chạy thử nghiệm offline
        setStatus(
            String.format("Đặt giá thành công %,.0f VNĐ cho: %s (chế độ thử nghiệm)", amount, selectedItem),
            false
        );
      }

      if (bidAmountField != null) {
        bidAmountField.clear();
      }

    } catch (NumberFormatException e) {
      setStatus("Số tiền không hợp lệ! Vui lòng chỉ nhập số.", true);
    } catch (Exception e) {
      setStatus("Lỗi khi đặt giá: " + e.getMessage(), true);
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
