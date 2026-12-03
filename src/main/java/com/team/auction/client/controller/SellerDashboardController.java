package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.io.File;
import java.math.BigDecimal;
import java.util.HashMap;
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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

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

  /**
   * Mục tiêu: Mở hộp thoại FileChooser chọn ảnh sản phẩm từ máy tính và hiển thị ảnh xem trước.
   * Lý do: Giúp người bán trực quan kiểm tra ảnh sản phẩm trước khi đăng lên hệ thống.
   * Triển khai: Lọc định dạng ảnh phổ biến, lưu URI vào selectedImageUri và nạp lên itemImagePreview.
   */
  @FXML
  public void handleChooseItemImage() {
    FileChooser chooser = new FileChooser();
    chooser.setTitle("Chọn ảnh sản phẩm");
    chooser.getExtensionFilters().add(
        new FileChooser.ExtensionFilter(
            "Ảnh (*.png, *.jpg, *.jpeg, *.gif)", "*.png", "*.jpg", "*.jpeg", "*.gif"));

    File file = chooser.showOpenDialog(ClientApp.getPrimaryStage());
    if (file != null && file.exists()) {
      selectedImageUri = file.toURI().toString();
      if (itemImagePreview != null) {
        Image img = new Image(selectedImageUri, 60, 60, true, true);
        if (!img.isError()) {
          itemImagePreview.setImage(img);
        }
      }
      setLabelMessage(itemMessageLabel, "Đã chọn ảnh: " + file.getName(), false);
    }
  }

  /**
   * Mục tiêu: Kiểm tra dữ liệu nhập và gửi yêu cầu CREATE_ITEM bất đồng bộ lên Server.
   * Lý do: Tạo sản phẩm mới không chặn JavaFX Application Thread và báo kết quả ngay dưới nút.
   * Triển khai: Gọi validateNewItem(...), đóng gói payload JSON, gửi qua ClientModel và xóa trắng form khi thành công.
   */
  @FXML
  public void handleCreateItem() {
    String category = categoryComboBox != null ? categoryComboBox.getValue() : "ELECTRONICS";
    String name = itemNameField != null ? itemNameField.getText().trim() : "";
    String description = itemDescriptionArea != null ? itemDescriptionArea.getText().trim() : "";
    String condition = conditionComboBox != null ? conditionComboBox.getValue() : "NEW";
    String brand = itemBrandField != null ? itemBrandField.getText().trim() : "";
    String modelAttr = itemModelField != null ? itemModelField.getText().trim() : "";
    BigDecimal startPrice = MoneyInputFormatter.parseAmount(
        itemStartPriceField != null ? itemStartPriceField.getText().trim() : "");

    String error = validateNewItem(name, category, condition, startPrice);
    if (error != null) {
      setLabelMessage(itemMessageLabel, error, true);
      return;
    }

    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(itemMessageLabel, "Chưa kết nối tới máy chủ để thêm sản phẩm!", true);
      return;
    }

    setButtonDisabled(createItemButton, true);
    setLabelMessage(itemMessageLabel, "Đang thêm sản phẩm...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("category", category);
        payload.put("name", name);
        payload.put("description", description);
        payload.put("startingPrice", startPrice);
        payload.put("condition", condition);
        if (!brand.isBlank()) {
          payload.put("brand", brand);
        }
        if (!modelAttr.isBlank()) {
          payload.put("model", modelAttr);
        }
        if (selectedImageUri != null && !selectedImageUri.isBlank()) {
          payload.put("imageUrl", selectedImageUri);
        }

        Response res = model.sendAndWait(ActionType.CREATE_ITEM.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(itemMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(itemMessageLabel, "✓ Đã thêm sản phẩm", false);
          clearItemForm();
          loadMyItemsAsync();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              itemMessageLabel,
              err != null && !err.isBlank() ? err : "Thêm sản phẩm không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(itemMessageLabel, "Thao tác thêm sản phẩm bị gián đoạn.", true);
      } finally {
        setButtonDisabled(createItemButton, false);
      }
    }, "client-create-item-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Xóa trắng các trường nhập liệu trên form Thêm sản phẩm sau khi đăng thành công. */
  private void clearItemForm() {
    selectedImageUri = null;
    Platform.runLater(() -> {
      if (itemNameField != null) {
        itemNameField.clear();
      }
      if (itemDescriptionArea != null) {
        itemDescriptionArea.clear();
      }
      if (itemStartPriceField != null) {
        itemStartPriceField.clear();
      }
      if (itemBrandField != null) {
        itemBrandField.clear();
      }
      if (itemModelField != null) {
        itemModelField.clear();
      }
      if (itemImagePreview != null) {
        itemImagePreview.setImage(null);
      }
    });
  }

  /** Tải lại danh sách sản phẩm của tôi từ Server (hoàn thiện ở Commit 41). */
  protected void loadMyItemsAsync() {
    // Sẽ hoàn thiện ở bước kế tiếp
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
