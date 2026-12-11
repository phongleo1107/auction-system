package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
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
    configureMyItemsTable();
    configureMyAuctionsTable();
    renderTopBar();
    loadMyItemsAsync();
    loadMyAuctionsAsync();
  }

  /**
   * Mục tiêu: Cấu hình các cột cho bảng Sản phẩm của tôi và tự điền Item ID khi người dùng chọn dòng.
   * Lý do: Giúp người bán không phải gõ tay mã UUID dài khi tạo phiên đấu giá mới.
   * Triển khai: Gán cellValueFactory đọc từng khóa từ Map và lắng nghe selectedItemProperty của myItemsTable.
   */
  protected void configureMyItemsTable() {
    if (colItemId != null) {
      colItemId.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "itemId", "id")));
    }
    if (colItemName != null) {
      colItemName.setCellValueFactory(c -> new SimpleStringProperty(readString(c.getValue(), "name", "itemName")));
    }
    if (colItemCategory != null) {
      colItemCategory.setCellValueFactory(c -> new SimpleStringProperty(
          AuctionCardFactory.formatCategoryDisplay(readString(c.getValue(), "category"))));
    }
    if (colItemCondition != null) {
      colItemCondition.setCellValueFactory(c -> new SimpleStringProperty(
          formatConditionDisplay(readString(c.getValue(), "condition"))));
    }
    if (colItemPrice != null) {
      colItemPrice.setCellValueFactory(c -> new SimpleStringProperty(
          MoneyInputFormatter.formatCommaVnd(readBigDecimal(c.getValue(), "startingPrice"))));
    }
    if (myItemsTable != null) {
      myItemsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
        if (newRow != null && auctionItemIdField != null) {
          String id = readString(newRow, "itemId", "id");
          if (!id.isBlank()) {
            auctionItemIdField.setText(id);
          }
        }
      });
    }
  }

  /**
   * Mục tiêu: Cấu hình các cột cho bảng Phiên đấu giá của tôi kèm nút Đóng phiên ở cột Thao tác.
   * Lý do: Cho phép người bán theo dõi trạng thái phiên của mình và chủ động đóng phiên đang mở.
   * Triển khai: Dùng TableCell tùy biến tạo Button "Đóng", vô hiệu hóa nếu phiên đã kết thúc/hủy.
   */
  protected void configureMyAuctionsTable() {
    if (colAuctionItem != null) {
      colAuctionItem.setCellValueFactory(
          c -> new SimpleStringProperty(readString(c.getValue(), "itemName", "name", "auctionId", "id")));
    }
    if (colAuctionStatus != null) {
      colAuctionStatus.setCellValueFactory(c -> new SimpleStringProperty(
          AuctionCardFactory.formatStatusDisplay(readString(c.getValue(), "status"))));
    }
    if (colAuctionAction != null) {
      colAuctionAction.setCellFactory(col -> new TableCell<>() {
        private final Button closeBtn = new Button("Đóng");

        {
          closeBtn.getStyleClass().add("btn-outline");
          closeBtn.setOnAction(e -> {
            Map<String, Object> row = getTableView().getItems().get(getIndex());
            String aucId = readString(row, "auctionId", "id");
            if (!aucId.isBlank()) {
              closeMyAuctionAsync(aucId);
            }
          });
        }

        @Override
        protected void updateItem(Void item, boolean empty) {
          super.updateItem(item, empty);
          if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
            setGraphic(null);
            return;
          }
          Map<String, Object> row = getTableView().getItems().get(getIndex());
          String st = readString(row, "status").toUpperCase(Locale.ROOT);
          boolean canClose = "PENDING".equals(st) || "RUNNING".equals(st);
          closeBtn.setDisable(!canClose);
          setGraphic(closeBtn);
        }
      });
    }
  }

  /**
   * Mục tiêu: Tải danh sách phiên đấu giá của người bán (MY_AUCTIONS) từ Server trên luồng nền.
   * Lý do: Đồng bộ bảng Phiên đấu giá của tôi mà không làm đơ giao diện JavaFX.
   * Triển khai: Gửi MY_AUCTIONS qua ClientModel.sendAndWait() và đổ dữ liệu vào myAuctionsTable.
   */
  protected void loadMyAuctionsAsync() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      return;
    }
    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.MY_AUCTIONS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          List<Map<String, Object>> auctions = parseMapList(res.getData(), "auctions");
          Platform.runLater(() -> {
            if (myAuctionsTable != null) {
              myAuctionsTable.setItems(FXCollections.observableArrayList(auctions));
            }
          });
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-my-auctions-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Gửi yêu cầu CLOSE_MY_AUCTION bất đồng bộ để đóng một phiên đấu giá do người bán tạo.
   * Lý do: Cho phép người bán kết thúc sớm phiên đấu giá và tự tải lại bảng ngay khi thành công.
   * Triển khai: Chạy luồng nền gọi ClientModel.sendAndWait(CLOSE_MY_AUCTION), báo trạng thái và làm mới bảng.
   */
  protected void closeMyAuctionAsync(String auctionId) {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(auctionMessageLabel, "Chưa kết nối tới máy chủ!", true);
      return;
    }
    setLabelMessage(auctionMessageLabel, "Đang đóng phiên đấu giá...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("auctionId", auctionId);

        Response res = model.sendAndWait(
            ActionType.CLOSE_MY_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          setLabelMessage(auctionMessageLabel, "Đã đóng phiên đấu giá thành công!", false);
          loadMyAuctionsAsync();
        } else {
          String err = (res != null && res.getMessage() != null)
              ? res.getMessage()
              : "Không thể đóng phiên đấu giá!";
          setLabelMessage(auctionMessageLabel, err, true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-close-my-auction-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Chuyển mã tình trạng sản phẩm sang nhãn tiếng Việt dễ đọc. */
  public static String formatConditionDisplay(String condition) {
    if (condition == null || condition.isBlank()) {
      return "Mới";
    }
    switch (condition.trim().toUpperCase(Locale.ROOT)) {
      case "NEW":
        return "Mới";
      case "LIKE_NEW":
        return "Như mới";
      case "USED":
        return "Đã sử dụng";
      default:
        return condition;
    }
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
        Map<String, Object> attributes = new HashMap<>();
        if (!brand.isBlank()) {
          attributes.put("brand", brand);
        }
        if (!modelAttr.isBlank()) {
          attributes.put("model", modelAttr);
        }
        if (!attributes.isEmpty()) {
          payload.put("attributes", attributes);
        }
        String imageUriSnapshot = selectedImageUri;
        if (imageUriSnapshot != null && !imageUriSnapshot.isBlank()) {
          payload.put("imageUrl", imageUriSnapshot);
        }

        Response res = model.sendAndWait(ActionType.CREATE_ITEM.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(itemMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          if (imageUriSnapshot != null && !imageUriSnapshot.isBlank()) {
            model.putLocalItemImage(name, imageUriSnapshot);
            if (res.getData() instanceof Map<?, ?> createdMap) {
              Object rawId = createdMap.containsKey("itemId")
                  ? createdMap.get("itemId")
                  : createdMap.get("id");
              if (rawId != null && !rawId.toString().isBlank()) {
                model.putLocalItemImage(rawId.toString(), imageUriSnapshot);
              }
            }
          }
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

  /**
   * Mục tiêu: Tải danh sách sản phẩm của người bán (MY_ITEMS) từ Server trên luồng nền.
   * Lý do: Hiển thị đầy đủ các sản phẩm đã đăng lên bảng Sản phẩm của tôi mà không chặn UI.
   * Triển khai: Gửi MY_ITEMS qua ClientModel.sendAndWait() và nạp vào myItemsTable trên JavaFX Application Thread.
   */
  protected void loadMyItemsAsync() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      return;
    }
    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.MY_ITEMS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          List<Map<String, Object>> items = parseMapList(res.getData(), "items");
          Platform.runLater(() -> {
            if (myItemsTable != null) {
              myItemsTable.setItems(FXCollections.observableArrayList(items));
            }
          });
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }, "client-my-items-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Chuyển đổi phản hồi JSON thành danh sách Map chuẩn. */
  protected List<Map<String, Object>> parseMapList(Object rawData, String wrapperKey) {
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get(wrapperKey) instanceof List<?>) {
      listObj = wrapper.get(wrapperKey);
    }
    if (!(listObj instanceof List<?> rawList)) {
      return Collections.emptyList();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object entry : rawList) {
      if (entry instanceof Map<?, ?> map) {
        Map<String, Object> converted = new HashMap<>();
        map.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  protected static String readString(Map<String, Object> map, String... keys) {
    if (map == null) {
      return "";
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null && !val.toString().isBlank()) {
        return val.toString().trim();
      }
    }
    return "";
  }

  /** Đọc giá trị BigDecimal từ Map theo danh sách khóa ưu tiên. */
  protected static BigDecimal readBigDecimal(Map<String, Object> map, String... keys) {
    if (map == null) {
      return BigDecimal.ZERO;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val != null) {
        try {
          return new BigDecimal(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return BigDecimal.ZERO;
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

  /**
   * Mục tiêu: Kiểm tra dữ liệu nhập và gửi yêu cầu CREATE_AUCTION bất đồng bộ lên Server.
   * Lý do: Cho phép người bán mở phiên đấu giá mới từ sản phẩm đã đăng mà không làm treo UI.
   * Triển khai: Validate qua validateNewAuction(...), gửi payload JSON chứa itemId, durationMinutes, minBidStep.
   */
  @FXML
  public void handleCreateAuction() {
    String itemId = auctionItemIdField != null ? auctionItemIdField.getText().trim() : "";
    String durationText = auctionDurationField != null ? auctionDurationField.getText().trim() : "";
    BigDecimal step = MoneyInputFormatter.parseAmount(
        auctionStepField != null ? auctionStepField.getText().trim() : "");

    String error = validateNewAuction(itemId, durationText, step);
    if (error != null) {
      setLabelMessage(auctionMessageLabel, error, true);
      return;
    }

    int durationMinutes = Integer.parseInt(durationText);
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setLabelMessage(auctionMessageLabel, "Chưa kết nối tới máy chủ để tạo phiên đấu giá!", true);
      return;
    }

    setButtonDisabled(createAuctionButton, true);
    setLabelMessage(auctionMessageLabel, "Đang tạo phiên đấu giá...", false);

    Thread worker = new Thread(() -> {
      try {
        Map<String, Object> payload = new HashMap<>();
        payload.put("itemId", itemId);
        payload.put("durationMinutes", durationMinutes);
        payload.put("minBidStep", step);

        Response res = model.sendAndWait(ActionType.CREATE_AUCTION.name(), payload, RESPONSE_TIMEOUT_MS);
        if (res == null) {
          setLabelMessage(auctionMessageLabel, "Máy chủ không phản hồi (hết thời gian chờ).", true);
          return;
        }
        if (res.isSuccess()) {
          setLabelMessage(auctionMessageLabel, "✓ Đã tạo phiên đấu giá thành công!", false);
          Platform.runLater(() -> {
            if (auctionItemIdField != null) {
              auctionItemIdField.clear();
            }
          });
          loadMyAuctionsAsync();
        } else {
          String err = res.getMessage();
          setLabelMessage(
              auctionMessageLabel,
              err != null && !err.isBlank() ? err : "Tạo phiên đấu giá không thành công!",
              true);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        setLabelMessage(auctionMessageLabel, "Thao tác tạo phiên bị gián đoạn.", true);
      } finally {
        setButtonDisabled(createAuctionButton, false);
      }
    }, "client-create-auction-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /**
   * Mục tiêu: Kiểm tra hợp lệ mã sản phẩm, thời lượng (phút) và bước nhảy giá khi tạo phiên mới.
   * Lý do: Tách logic kiểm tra thuần để chặn dữ liệu sai trước khi gửi mạng và dễ viết unit test.
   * Triển khai: Kiểm tra itemId khác rỗng, thời lượng là số nguyên dương (1..10080 phút) và bước nhảy > 0.
   */
  public static String validateNewAuction(String itemId, String durationText, BigDecimal step) {
    if (itemId == null || itemId.isBlank()) {
      return "Vui lòng chọn hoặc nhập Item ID sản phẩm!";
    }
    if (durationText == null || !durationText.trim().matches("\\d+")) {
      return "Thời gian phiên phải là số nguyên dương (phút)!";
    }
    int minutes = Integer.parseInt(durationText.trim());
    if (minutes <= 0 || minutes > 10080) {
      return "Thời gian phiên phải trong khoảng 1 đến 10080 phút!";
    }
    if (step == null || step.compareTo(BigDecimal.ZERO) <= 0) {
      return "Bước nhảy giá phải lớn hơn 0 (VD: 500,000)!";
    }
    return null;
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
