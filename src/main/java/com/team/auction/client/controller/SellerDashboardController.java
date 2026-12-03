package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;

/**
 * Mục tiêu: Điều khiển Bảng điều khiển Người bán (seller_dashboard.fxml).
 * Lý do: Cho phép người dùng đăng sản phẩm mới, quản lý danh sách sản phẩm/phiên và tạo phiên đấu giá.
 * Triển khai: Gắn ComboBox danh mục/tình trạng, MoneyInputFormatter và tách hàm validate thuần.
 */
public class SellerDashboardController {

  protected static final long RESPONSE_TIMEOUT_MS = 5000L;

  @FXML protected Label avatarInitialLabel;
  @FXML protected Label sellerSummaryLabel;

  @FXML protected ComboBox<String> categoryComboBox;
  @FXML protected TextField itemNameField;
  @FXML protected TextArea itemDescriptionArea;
  @FXML protected TextField itemStartPriceField;
  @FXML protected ComboBox<String> conditionComboBox;
  @FXML protected TextField itemBrandField;
  @FXML protected TextField itemModelField;
  @FXML protected ImageView itemImagePreview;
  @FXML protected Button createItemButton;
  @FXML protected Label itemMessageLabel;

  @FXML protected TableView<Map<String, Object>> myItemsTable;
  @FXML protected TableColumn<Map<String, Object>, String> colItemId;
  @FXML protected TableColumn<Map<String, Object>, String> colItemName;
  @FXML protected TableColumn<Map<String, Object>, String> colItemCategory;
  @FXML protected TableColumn<Map<String, Object>, String> colItemCondition;
  @FXML protected TableColumn<Map<String, Object>, String> colItemPrice;

  @FXML protected TableView<Map<String, Object>> myAuctionsTable;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionItem;
  @FXML protected TableColumn<Map<String, Object>, String> colAuctionStatus;
  @FXML protected TableColumn<Map<String, Object>, Void> colAuctionAction;

  @FXML protected TextField auctionItemIdField;
  @FXML protected TextField auctionDurationField;
  @FXML protected TextField auctionStepField;
  @FXML protected Button createAuctionButton;
  @FXML protected Label auctionMessageLabel;

  protected String selectedImageUri;

  /**
   * Mục tiêu: Khởi tạo các lựa chọn ComboBox, bộ định dạng tiền và thông tin doanh thu trên TopBar.
   * Lý do: Chuẩn bị form nhập liệu sạch và đồng bộ thông tin người bán ngay khi mở Dashboard.
   * Triển khai: Nạp giá trị mặc định cho categoryComboBox, conditionComboBox và gắn MoneyInputFormatter.
   */
  @FXML
  public void initialize() {
    if (categoryComboBox != null) {
      categoryComboBox.setItems(
          FXCollections.observableArrayList("ELECTRONICS", "ART", "VEHICLE", "OTHER"));
      categoryComboBox.getSelectionModel().selectFirst();
    }
    if (conditionComboBox != null) {
      conditionComboBox.setItems(FXCollections.observableArrayList("NEW", "LIKE_NEW", "USED"));
      conditionComboBox.getSelectionModel().selectFirst();
    }
    MoneyInputFormatter.attach(itemStartPriceField);
    MoneyInputFormatter.attach(auctionStepField);
    renderTopBar();
  }

  /** Cập nhật tên người bán và tổng doanh thu trên thanh TopBar. */
  protected void renderTopBar() {
    ClientModel model = ClientModel.getInstance();
    Platform.runLater(() -> {
      String uname = model.getUsername() != null ? model.getUsername() : "Người bán";
      if (avatarInitialLabel != null && !uname.isBlank()) {
        avatarInitialLabel.setText(uname.substring(0, 1).toUpperCase(Locale.ROOT));
      }
      if (sellerSummaryLabel != null) {
        sellerSummaryLabel.setText(
            uname + " | Doanh thu: " + MoneyInputFormatter.formatCommaVnd(model.getRevenue()));
      }
    });
  }

  /** Chọn ảnh sản phẩm từ máy tính để xem trước (hoàn thiện ở Commit 40). */
  @FXML
  public void handleChooseItemImage() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /**
   * Mục tiêu: Kiểm tra dữ liệu nhập trên form Thêm sản phẩm mới trước khi gửi lên Server.
   * Lý do: Chặn sản phẩm thiếu tên hoặc giá khởi điểm không hợp lệ ngay tại Client.
   * Triển khai: Gọi validateNewItem(...) và hiển thị thông báo trên itemMessageLabel.
   */
  @FXML
  public void handleCreateItem() {
    String category = categoryComboBox != null ? categoryComboBox.getValue() : "ELECTRONICS";
    String name = itemNameField != null ? itemNameField.getText().trim() : "";
    String condition = conditionComboBox != null ? conditionComboBox.getValue() : "NEW";
    BigDecimal startPrice = MoneyInputFormatter.parseAmount(
        itemStartPriceField != null ? itemStartPriceField.getText().trim() : "");

    String error = validateNewItem(name, category, condition, startPrice);
    if (error != null) {
      setLabelMessage(itemMessageLabel, error, true);
      return;
    }
    setLabelMessage(itemMessageLabel, "Thông tin sản phẩm hợp lệ.", false);
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ các trường bắt buộc khi tạo sản phẩm mới.
   * Lý do: Tách hàm kiểm tra thuần để tái sử dụng và dễ viết unit test.
   * Triển khai: Kiểm tra tên không rỗng, danh mục/tình trạng khác rỗng và giá khởi điểm > 0.
   */
  public static String validateNewItem(
      String name, String category, String condition, BigDecimal startingPrice) {
    if (name == null || name.isBlank()) {
      return "Vui lòng nhập tên sản phẩm!";
    }
    if (category == null || category.isBlank()) {
      return "Vui lòng chọn danh mục sản phẩm!";
    }
    if (condition == null || condition.isBlank()) {
      return "Vui lòng chọn tình trạng sản phẩm!";
    }
    if (startingPrice == null || startingPrice.compareTo(BigDecimal.ZERO) <= 0) {
      return "Giá khởi điểm phải lớn hơn 0 (VD: 1,000,000)!";
    }
    return null;
  }

  /** Gửi yêu cầu tạo phiên đấu giá mới lên Server (hoàn thiện ở Commit 43). */
  @FXML
  public void handleCreateAuction() {
    // Sẽ hoàn thiện ở bước kế tiếp
  }

  /**
   * Mục tiêu: Điều hướng quay lại màn hình danh sách các phiên đấu giá.
   * Lý do: Cho phép người bán trở về sàn đấu giá chính nhanh chóng.
   * Triển khai: Gọi ClientApp.switchScene("auction_list.fxml").
   */
  @FXML
  public void goBack() {
    ClientApp.switchScene("auction_list.fxml");
  }

  /**
   * Mục tiêu: Điều hướng sang màn hình Hồ sơ cá nhân từ Dashboard người bán.
   * Lý do: Cho phép người bán xem chi tiết số dư, doanh thu và cập nhật tài khoản.
   * Triển khai: Gọi ClientApp.switchScene("profile.fxml").
   */
  @FXML
  public void goToProfile() {
    ClientApp.switchScene("profile.fxml");
  }

  /** Hiển thị thông báo lỗi hoặc thành công lên Label an toàn trên JavaFX Application Thread. */
  protected void setLabelMessage(Label target, String message, boolean isError) {
    Platform.runLater(() -> {
      if (target == null) {
        return;
      }
      target.getStyleClass().removeAll("text-error", "text-success");
      target.getStyleClass().add(isError ? "text-error" : "text-success");
      target.setText(message != null ? message : "");
    });
  }

  /** Khóa hoặc mở lại Button an toàn trên JavaFX Application Thread. */
  protected void setButtonDisabled(Button button, boolean disabled) {
    Platform.runLater(() -> {
      if (button != null) {
        button.setDisable(disabled);
      }
    });
  }
}
