package com.team.auction.client.controller;

import com.team.auction.client.ClientApp;
import com.team.auction.client.model.ClientModel;
import com.team.auction.client.util.AuctionCardFactory;
import com.team.auction.client.util.MoneyInputFormatter;
import com.team.auction.client.util.ProductImageCodec;
import com.team.auction.client.util.ThemeManager;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Response;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * Mục tiêu: Điều khiển màn hình Trang chủ đấu giá (auction_list.fxml) theo bố cục Master-Detail 2 cột.
 * Lý do: Hiển thị danh sách phiên đấu giá trực quan, lọc nhanh theo trạng thái/danh mục và xem chi tiết ngay bên phải.
 * Triển khai: Tải LIST_AUCTIONS bất đồng bộ, lọc trên cache và đồng bộ khung xem trước cùng đồng hồ đếm ngược.
 */
public class AuctionListController {

  protected static final String STATUS_ALL = "ALL";
  protected static final long RESPONSE_TIMEOUT_MS = 5000L;

  private static final String CAT_ALL_LABEL = "Loại sản phẩm: Tất cả";

  @FXML protected TextField searchField;
  @FXML protected Label balanceSummaryLabel;
  @FXML protected Button adminButton;
  @FXML protected Button themeToggleButton;
  @FXML protected Button refreshButton;
  @FXML protected Label countSummaryLabel;
  @FXML protected Label statusMessageLabel;

  @FXML protected Button btnStatusAll;
  @FXML protected Button btnStatusRunning;
  @FXML protected Button btnStatusPending;
  @FXML protected Button btnStatusFinished;
  @FXML protected ComboBox<String> categoryComboBox;

  @FXML protected VBox auctionListContainer;
  @FXML protected VBox detailPane;
  @FXML protected ImageView detailImageView;
  @FXML protected Label detailNameLabel;
  @FXML protected Label detailCategoryLabel;
  @FXML protected Label detailPriceLabel;
  @FXML protected Label detailBidCountLabel;
  @FXML protected Label detailCountdownLabel;
  @FXML protected Button detailBidButton;
  @FXML protected Hyperlink detailHistoryLink;

  private String selectedStatus = STATUS_ALL;
  private String selectedAuctionId;
  private Map<String, Object> selectedAuctionData;
  private Timeline previewCountdownTimeline;

  /**
   * Mục tiêu: Khởi tạo bộ lọc, thanh đầu trang, danh sách phiên và đồng hồ xem trước khi nạp FXML.
   * Lý do: Hiển thị tức thì danh sách phiên có sẵn trong cache rồi đồng bộ dữ liệu mới nhất từ Server.
   * Triển khai: Nạp mục cho categoryComboBox, gắn listener tìm kiếm, chạy refreshAuctions() và bộ đếm 1 giây.
   */
  @FXML
  public void initialize() {
    if (categoryComboBox != null) {
      categoryComboBox.setItems(FXCollections.observableArrayList(
          CAT_ALL_LABEL,
          "Loại sản phẩm: Điện tử",
          "Loại sản phẩm: Nghệ thuật",
          "Loại sản phẩm: Phương tiện",
          "Loại sản phẩm: Thời trang",
          "Loại sản phẩm: Sưu tầm",
          "Loại sản phẩm: Khác"));
      categoryComboBox.getSelectionModel().selectFirst();
    }
    if (searchField != null) {
      searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFiltersAndRender());
    }
    if (detailImageView != null && detailPane != null) {
      detailImageView.fitWidthProperty().bind(
          Bindings.min(460.0, Bindings.max(200.0, detailPane.widthProperty().subtract(64.0))));
    }
    renderTopBarUser();
    ThemeManager.updateToggleButton(themeToggleButton);
    applyFiltersAndRender();
    startPreviewCountdown();
    refreshAuctions();
  }

  /** Cập nhật số dư người dùng và trạng thái hiển thị nút Quản trị theo phân quyền trên TopBar. */
  protected void renderTopBarUser() {
    ClientModel model = ClientModel.getInstance();
    Platform.runLater(() -> {
      String balanceText = MoneyInputFormatter.formatCommaVnd(model.getBalance());
      if (balanceSummaryLabel != null) {
        balanceSummaryLabel.setText("Số dư: " + balanceText);
      }
      if (adminButton != null) {
        boolean isAdmin = model.isAdmin();
        adminButton.setVisible(isAdmin);
        adminButton.setManaged(isAdmin);
      }
    });
  }

  /** Lọc hiển thị tất cả các phiên đấu giá. */
  @FXML
  public void filterStatusAll() {
    selectStatus(STATUS_ALL, btnStatusAll);
  }

  /** Lọc hiển thị các phiên đấu giá đang diễn ra (RUNNING). */
  @FXML
  public void filterStatusRunning() {
    selectStatus("RUNNING", btnStatusRunning);
  }

  /** Lọc hiển thị các phiên đấu giá sắp diễn ra (PENDING). */
  @FXML
  public void filterStatusPending() {
    selectStatus("PENDING", btnStatusPending);
  }

  /** Lọc hiển thị các phiên đấu giá đã kết thúc (FINISHED). */
  @FXML
  public void filterStatusFinished() {
    selectStatus("FINISHED", btnStatusFinished);
  }

  /** Xử lý khi người dùng thay đổi lựa chọn danh mục trong ComboBox. */
  @FXML
  public void handleCategoryChange() {
    applyFiltersAndRender();
  }

  /** Xử lý khi người dùng nhấn nút Tìm kiếm hoặc Enter trong ô tìm kiếm. */
  @FXML
  public void handleSearch() {
    applyFiltersAndRender();
  }

  /** Xử lý sự kiện nhấn nút Làm mới để tải lại danh sách phiên mới nhất từ Server. */
  @FXML
  public void handleRefresh() {
    refreshAuctions();
  }

  /** Cập nhật trạng thái bộ lọc đang chọn, đổi kiểu nút active và vẽ lại danh sách phiên. */
  private void selectStatus(String status, Button activeBtn) {
    this.selectedStatus = status;
    Button[] statusButtons = {btnStatusAll, btnStatusRunning, btnStatusPending, btnStatusFinished};
    for (Button btn : statusButtons) {
      if (btn != null) {
        btn.getStyleClass().removeAll("filter-pill", "filter-pill-active");
        btn.getStyleClass().add(btn == activeBtn ? "filter-pill-active" : "filter-pill");
      }
    }
    applyFiltersAndRender();
  }

  /** Trả về tập mã danh mục đang được chọn từ ComboBox (rỗng nghĩa là chọn tất cả). */
  protected Set<String> getSelectedCategories() {
    Set<String> selected = new HashSet<>();
    if (categoryComboBox == null || categoryComboBox.getValue() == null) {
      return selected;
    }
    String val = categoryComboBox.getValue();
    if (val.contains("Điện tử")) {
      selected.add("ELECTRONICS");
    } else if (val.contains("Nghệ thuật")) {
      selected.add("ART");
    } else if (val.contains("Phương tiện")) {
      selected.add("VEHICLE");
    } else if (val.contains("Thời trang")) {
      selected.add("FASHION");
    } else if (val.contains("Sưu tầm")) {
      selected.add("COLLECTIBLE");
    } else if (val.contains("Khác")) {
      selected.add("OTHER");
    }
    return selected;
  }

  /**
   * Mục tiêu: Lọc danh sách phiên trong bộ nhớ đệm và vẽ lại cột danh sách cùng khung chi tiết bên phải.
   * Lý do: Phản hồi ngay lập tức mọi thao tác tìm kiếm và lọc mà không cần chờ mạng.
   * Triển khai: Lọc theo trạng thái, danh mục, từ khóa; tự chọn phiên đầu tiên nếu phiên cũ không còn trong kết quả.
   */
  protected void applyFiltersAndRender() {
    List<Map<String, Object>> allAuctions = ClientModel.getInstance().getCachedAuctions();
    Set<String> categories = getSelectedCategories();
    String keyword = searchField != null ? searchField.getText().trim() : "";

    List<Map<String, Object>> filtered = new ArrayList<>();
    for (Map<String, Object> auction : allAuctions) {
      if (matchesFilters(auction, selectedStatus, categories, keyword)) {
        filtered.add(auction);
      }
    }

    // Duy trì hoặc tự chọn phiên đầu tiên cho khung chi tiết bên phải
    Map<String, Object> nextSelected = null;
    for (Map<String, Object> a : filtered) {
      String id = readString(a, "auctionId", "id");
      if (selectedAuctionId != null && selectedAuctionId.equals(id)) {
        nextSelected = a;
        break;
      }
    }
    if (nextSelected == null && !filtered.isEmpty()) {
      nextSelected = filtered.get(0);
    }
    this.selectedAuctionData = nextSelected;
    this.selectedAuctionId = nextSelected != null ? readString(nextSelected, "auctionId", "id") : null;

    final int totalCount = allAuctions.size();
    Platform.runLater(() -> {
      if (countSummaryLabel != null) {
        countSummaryLabel.setText("Hiển thị " + filtered.size() + " / " + totalCount + " phiên");
      }
      renderMasterList(filtered);
      renderDetailPreview(selectedAuctionData);
    });
  }

  /** Kết xuất danh sách phiên đấu giá ở cột trái theo thiết kế hàng ngang gọn đẹp. */
  private void renderMasterList(List<Map<String, Object>> auctions) {
    if (auctionListContainer == null) {
      return;
    }
    auctionListContainer.getChildren().clear();

    if (auctions.isEmpty()) {
      Label emptyLabel = new Label("Chưa có phiên đấu giá phù hợp.");
      emptyLabel.getStyleClass().add("text-muted");
      emptyLabel.setStyle("-fx-padding: 28;");
      auctionListContainer.getChildren().add(emptyLabel);
      return;
    }

    for (Map<String, Object> auction : auctions) {
      HBox row = buildMasterRow(auction);
      auctionListContainer.getChildren().add(row);
    }
  }

  /** Tạo một dòng phiên đấu giá trong cột trái (thumbnail, tên + loại, giá + trạng thái + lượt bid). */
  private HBox buildMasterRow(Map<String, Object> auction) {
    String auctionId = readString(auction, "auctionId", "id");
    String itemId = readString(auction, "itemId");
    String itemName = readString(auction, "itemName", "name", "title");
    if (itemName.isBlank()) {
      itemName = "Phiên #" + auctionId;
    }
    String category = readString(auction, "category", "itemCategory");
    String status = readString(auction, "status");
    String imageUrl = readString(auction, "imageUrl", "imagePath");
    BigDecimal currentPrice = readBigDecimal(auction, "currentPrice", "startingPrice");
    int bidCount = readInt(auction, "bidCount", "totalBids");

    HBox row = new HBox(12.0);
    row.setAlignment(Pos.CENTER_LEFT);
    boolean isSelected = auctionId.equals(selectedAuctionId);
    row.getStyleClass().add(isSelected ? "auction-list-row-active" : "auction-list-row");

    // Thumbnail 68x52
    StackPane thumbBox = new StackPane();
    thumbBox.setPrefSize(68.0, 52.0);
    thumbBox.setMinSize(68.0, 52.0);
    thumbBox.setMaxSize(68.0, 52.0);
    thumbBox.setStyle("-fx-background-color: #f8fafc; -fx-background-radius: 6; "
        + "-fx-border-color: #e2e8f0; -fx-border-radius: 6;");
    String description = readString(auction, "itemDescription", "description");
    String resolvedUrl = AuctionCardFactory.resolveProductImageUrl(
        imageUrl, itemId, itemName, category, description);
    if (resolvedUrl != null && !resolvedUrl.isBlank()) {
      try {
        Image img = ProductImageCodec.loadJavaFxImage(resolvedUrl);
        if (img != null && !img.isError()) {
          ImageView iv = new ImageView(img);
          iv.setFitWidth(64.0);
          iv.setFitHeight(48.0);
          iv.setPreserveRatio(true);
          iv.setSmooth(true);
          Rectangle clip = new Rectangle(68.0, 52.0);
          clip.setArcWidth(10.0);
          clip.setArcHeight(10.0);
          thumbBox.setClip(clip);
          thumbBox.getChildren().add(iv);
        }
      } catch (IllegalArgumentException ignored) {
        // Bỏ qua nếu URL ảnh không hợp lệ
      }
    }

    // Cột giữa: Tên + Loại
    VBox infoBox = new VBox(4.0);
    infoBox.setAlignment(Pos.CENTER_LEFT);
    Label nameLbl = new Label(itemName);
    nameLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
    nameLbl.setWrapText(true);
    Label catLbl = new Label(AuctionCardFactory.formatCategoryDisplay(category));
    catLbl.getStyleClass().add("text-muted");
    infoBox.getChildren().addAll(nameLbl, catLbl);

    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    // Cột phải: Giá + Trạng thái + Lượt bid
    VBox rightBox = new VBox(3.0);
    rightBox.setAlignment(Pos.CENTER_RIGHT);
    Label priceLbl = new Label(MoneyInputFormatter.formatCommaVnd(currentPrice));
    priceLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");

    Label statusLbl = new Label("● " + AuctionCardFactory.formatStatusDisplay(status));
    statusLbl.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: "
        + resolveStatusTextColor(status) + ";");

    Label bidsLbl = new Label("Lượt bid: " + bidCount);
    bidsLbl.getStyleClass().add("text-muted");
    rightBox.getChildren().addAll(priceLbl, statusLbl, bidsLbl);

    row.getChildren().addAll(thumbBox, infoBox, spacer, rightBox);
    row.setOnMouseClicked(event -> {
      this.selectedAuctionId = auctionId;
      this.selectedAuctionData = auction;
      applyFiltersAndRender();
      if (event.getClickCount() == 2) {
        openAuctionRoom(auctionId);
      }
    });
    return row;
  }

  /** Cập nhật khung xem trước chi tiết ở cột phải theo phiên đang được chọn. */
  private void renderDetailPreview(Map<String, Object> auction) {
    if (auction == null) {
      if (detailNameLabel != null) {
        detailNameLabel.setText("Chưa chọn phiên đấu giá");
      }
      if (detailCategoryLabel != null) {
        detailCategoryLabel.setText("-");
      }
      if (detailPriceLabel != null) {
        detailPriceLabel.setText("0 VNĐ");
      }
      if (detailBidCountLabel != null) {
        detailBidCountLabel.setText("Lượt bid: 0");
      }
      if (detailCountdownLabel != null) {
        detailCountdownLabel.setText("⏱ Còn --:--:--");
      }
      if (detailImageView != null) {
        detailImageView.setImage(null);
      }
      if (detailBidButton != null) {
        detailBidButton.setDisable(true);
      }
      if (detailHistoryLink != null) {
        detailHistoryLink.setDisable(true);
      }
      return;
    }

    String itemId = readString(auction, "itemId");
    String itemName = readString(auction, "itemName", "name", "title");
    String category = readString(auction, "category", "itemCategory");
    String imageUrl = readString(auction, "imageUrl", "imagePath");
    BigDecimal currentPrice = readBigDecimal(auction, "currentPrice", "startingPrice");
    int bidCount = readInt(auction, "bidCount", "totalBids");

    if (detailNameLabel != null) {
      detailNameLabel.setText(itemName.isBlank() ? "Phiên đấu giá" : itemName);
    }
    if (detailCategoryLabel != null) {
      detailCategoryLabel.setText(AuctionCardFactory.formatCategoryDisplay(category));
    }
    if (detailPriceLabel != null) {
      detailPriceLabel.setText(MoneyInputFormatter.formatCommaVnd(currentPrice));
    }
    if (detailBidCountLabel != null) {
      detailBidCountLabel.setText("Lượt bid: " + bidCount);
    }
    if (detailBidButton != null) {
      detailBidButton.setDisable(false);
    }
    if (detailHistoryLink != null) {
      detailHistoryLink.setDisable(false);
    }

    if (detailImageView != null) {
      String description = readString(auction, "itemDescription", "description");
      String resolvedUrl = AuctionCardFactory.resolveProductImageUrl(
          imageUrl, itemId, itemName, category, description);
      if (resolvedUrl != null && !resolvedUrl.isBlank()) {
        try {
          Image img = ProductImageCodec.loadJavaFxImage(resolvedUrl);
          detailImageView.setImage((img != null && !img.isError()) ? img : null);
        } catch (IllegalArgumentException ignored) {
          detailImageView.setImage(null);
        }
      } else {
        detailImageView.setImage(null);
      }
    }
    updatePreviewCountdownLabel();
  }

  /** Khởi chạy đồng hồ đếm ngược 1 giây cho khung xem trước chi tiết phiên đang chọn. */
  private void startPreviewCountdown() {
    stopPreviewCountdown();
    previewCountdownTimeline = new Timeline(
        new KeyFrame(javafx.util.Duration.seconds(1), e -> updatePreviewCountdownLabel()));
    previewCountdownTimeline.setCycleCount(Timeline.INDEFINITE);
    previewCountdownTimeline.play();
  }

  /** Dừng đồng hồ đếm ngược xem trước khi rời khỏi màn hình Trang chủ. */
  private void stopPreviewCountdown() {
    if (previewCountdownTimeline != null) {
      previewCountdownTimeline.stop();
      previewCountdownTimeline = null;
    }
  }

  /** Cập nhật chuỗi thời gian còn lại cho phiên đang xem trước ở cột phải. */
  private void updatePreviewCountdownLabel() {
    if (detailCountdownLabel == null || selectedAuctionData == null) {
      return;
    }
    String status = readString(selectedAuctionData, "status").toUpperCase(Locale.ROOT);
    if ("FINISHED".equals(status) || "PAID".equals(status)
        || "CANCELED".equals(status) || "CANCELLED".equals(status)) {
      detailCountdownLabel.setText("⏱ Phiên đã kết thúc");
      return;
    }
    String endRaw = readString(selectedAuctionData, "endTime");
    if (!endRaw.isBlank()) {
      try {
        LocalDateTime endTime = LocalDateTime.parse(endRaw);
        long remain = Math.max(0L, Duration.between(LocalDateTime.now(), endTime).getSeconds());
        detailCountdownLabel.setText("⏱ Còn " + formatHms(remain));
        return;
      } catch (Exception ignored) {
        // Thử dùng remainingSeconds nếu không parse được ISO-8601
      }
    }
    int fallbackSec = readInt(selectedAuctionData, "remainingSeconds");
    detailCountdownLabel.setText(fallbackSec > 0 ? "⏱ Còn " + formatHms(fallbackSec) : "⏱ Còn --:--:--");
  }

  /** Định dạng số giây sang chuỗi HH:mm:ss cho khung xem trước. */
  private static String formatHms(long totalSeconds) {
    long h = totalSeconds / 3600;
    long m = (totalSeconds % 3600) / 60;
    long s = totalSeconds % 60;
    return String.format("%02d:%02d:%02d", h, m, s);
  }

  /** Trả về mã màu chữ tương ứng với từng trạng thái phiên trên cột trái. */
  private static String resolveStatusTextColor(String status) {
    if (status == null) {
      return "#64748b";
    }
    switch (status.trim().toUpperCase(Locale.ROOT)) {
      case "RUNNING":
        return "#16a34a";
      case "PENDING":
        return "#d97706";
      case "PAID":
        return "#2563eb";
      default:
        return "#64748b";
    }
  }

  /**
   * Mục tiêu: Kiểm tra một phiên đấu giá có thỏa mãn đồng thời bộ lọc trạng thái, danh mục và từ khóa tìm kiếm hay không.
   * Lý do: Tách hàm lọc thuần khỏi JavaFX để dễ tái sử dụng và viết unit test kiểm chứng chính xác.
   * Triển khai: So khớp trạng thái (nếu khác ALL), kiểm tra danh mục thuộc tập selectedCategories và tên/ID chứa keyword.
   */
  public static boolean matchesFilters(
      Map<String, Object> auction,
      String statusFilter,
      Set<String> selectedCategories,
      String keyword) {
    return matchesStatusFilter(auction, statusFilter)
        && matchesCategoryFilter(auction, selectedCategories)
        && matchesSearchQuery(auction, keyword);
  }

  /**
   * Mục tiêu: Kiểm tra phiên đấu giá có khớp bộ lọc trạng thái hay không.
   * Lý do: Tách điều kiện lọc trạng thái để dễ tái sử dụng và viết unit test độc lập.
   * Triển khai: Trả về true nếu statusFilter là ALL hoặc khớp không phân biệt hoa thường (gồm CANCELED/CANCELLED).
   */
  public static boolean matchesStatusFilter(Map<String, Object> auction, String statusFilter) {
    if (auction == null) {
      return false;
    }
    if (statusFilter == null || statusFilter.isBlank() || STATUS_ALL.equalsIgnoreCase(statusFilter)) {
      return true;
    }
    String auctionStatus = readString(auction, "status").toUpperCase(Locale.ROOT);
    if (statusFilter.equalsIgnoreCase(auctionStatus)) {
      return true;
    }
    return "CANCELED".equalsIgnoreCase(statusFilter) && "CANCELLED".equalsIgnoreCase(auctionStatus);
  }

  /**
   * Mục tiêu: Kiểm tra phiên đấu giá có thuộc tập danh mục sản phẩm được chọn hay không.
   * Lý do: Tách điều kiện lọc danh mục khỏi JavaFX để kiểm thử độc lập và bảo trì gọn gàng.
   * Triển khai: Nếu tập rỗng thì khớp tất cả; ngược lại đối chiếu category/itemCategory (mặc định OTHER).
   */
  public static boolean matchesCategoryFilter(
      Map<String, Object> auction, Set<String> selectedCategories) {
    if (auction == null) {
      return false;
    }
    if (selectedCategories == null || selectedCategories.isEmpty()) {
      return true;
    }
    String auctionCategory = readString(auction, "category", "itemCategory").toUpperCase(Locale.ROOT);
    if (auctionCategory.isBlank()) {
      auctionCategory = "OTHER";
    }
    return selectedCategories.contains(auctionCategory);
  }

  /**
   * Mục tiêu: Kiểm tra phiên đấu giá có khớp từ khóa tìm kiếm theo tên sản phẩm hoặc mã phiên hay không.
   * Lý do: Tái sử dụng logic tìm kiếm thống nhất cho cả màn hình Trang chủ và màn hình Quản trị Admin.
   * Triển khai: So khớp không phân biệt hoa thường giữa từ khóa với tên sản phẩm hoặc auctionId/id.
   */
  public static boolean matchesSearchQuery(Map<String, Object> auction, String keyword) {
    if (auction == null) {
      return false;
    }
    if (keyword == null || keyword.isBlank()) {
      return true;
    }
    String lowerKey = keyword.trim().toLowerCase(Locale.ROOT);
    String name = readString(auction, "itemName", "name", "title").toLowerCase(Locale.ROOT);
    String id = readString(auction, "auctionId", "id").toLowerCase(Locale.ROOT);
    return name.contains(lowerKey) || id.contains(lowerKey);
  }

  /**
   * Mục tiêu: Gửi yêu cầu LIST_AUCTIONS và GET_PROFILE bất đồng bộ tới Server để làm mới danh sách và số dư.
   * Lý do: Luôn lấy dữ liệu thật từ Server mà không chặn luồng giao diện JavaFX.
   * Triển khai: Chạy luồng nền gọi ClientModel.sendAndWait(), cập nhật cache và gọi applyFiltersAndRender().
   */
  protected void refreshAuctions() {
    ClientModel model = ClientModel.getInstance();
    if (!model.isConnected()) {
      setStatusMessage("Chưa kết nối tới máy chủ để tải danh sách phiên.");
      return;
    }

    setRefreshDisabled(true);
    Thread worker = new Thread(() -> {
      try {
        Response res = model.sendAndWait(
            ActionType.LIST_AUCTIONS.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (res != null && res.isSuccess()) {
          List<Map<String, Object>> parsed = parseAuctionList(res.getData());
          model.setCachedAuctions(parsed);
          setStatusMessage("");
          applyFiltersAndRender();
        } else {
          String err = (res != null && res.getMessage() != null && !res.getMessage().isBlank())
              ? res.getMessage()
              : "Không thể tải danh sách phiên từ máy chủ.";
          setStatusMessage(err);
        }

        // Đồng bộ lại số dư mới nhất cho TopBar
        Response profileRes = model.sendAndWait(
            ActionType.GET_PROFILE.name(), Collections.emptyMap(), RESPONSE_TIMEOUT_MS);
        if (profileRes != null && profileRes.isSuccess() && profileRes.getData() instanceof Map<?, ?> map) {
          BigDecimal bal = readBigDecimal(map, "balance");
          model.setBalance(bal);
          renderTopBarUser();
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        setRefreshDisabled(false);
      }
    }, "client-list-auctions-worker");
    worker.setDaemon(true);
    worker.start();
  }

  /** Chuyển đổi dữ liệu phản hồi JSON từ LIST_AUCTIONS sang danh sách Map chuẩn. */
  protected List<Map<String, Object>> parseAuctionList(Object rawData) {
    Object listObj = rawData;
    if (rawData instanceof Map<?, ?> wrapper && wrapper.get("auctions") instanceof List<?>) {
      listObj = wrapper.get("auctions");
    }
    if (!(listObj instanceof List<?> rawList)) {
      return Collections.emptyList();
    }
    List<Map<String, Object>> result = new ArrayList<>();
    for (Object item : rawList) {
      if (item instanceof Map<?, ?> rawMap) {
        Map<String, Object> converted = new HashMap<>();
        rawMap.forEach((k, v) -> {
          if (k != null) {
            converted.put(k.toString(), v);
          }
        });
        result.add(converted);
      }
    }
    return result;
  }

  /** Mở Phòng đấu giá của phiên đang được chọn trên khung xem trước bên phải. */
  @FXML
  public void openSelectedAuction() {
    if (selectedAuctionId != null && !selectedAuctionId.isBlank()) {
      openAuctionRoom(selectedAuctionId);
    }
  }

  /** Lưu mã phiên đã chọn vào ClientModel và chuyển sang Phòng đấu giá (bidding.fxml). */
  protected void openAuctionRoom(String auctionId) {
    stopPreviewCountdown();
    ClientModel.getInstance().setSelectedAuctionId(auctionId);
    ClientApp.switchScene("bidding.fxml");
  }

  /** Điều hướng sang màn hình Bảng điều khiển Người bán để tạo sản phẩm / phiên đấu giá mới. */
  @FXML
  public void openCreateAuction() {
    stopPreviewCountdown();
    ClientApp.switchScene("seller_dashboard.fxml");
  }

  /** Điều hướng sang màn hình Hồ sơ cá nhân. */
  @FXML
  public void openProfile() {
    stopPreviewCountdown();
    ClientApp.switchScene("profile.fxml");
  }

  /** Điều hướng sang màn hình Quản trị (chỉ hiển thị với tài khoản ADMIN). */
  @FXML
  public void openAdminPanel() {
    if (!ClientModel.getInstance().isAdmin()) {
      return;
    }
    stopPreviewCountdown();
    ClientApp.switchScene("admin_panel.fxml");
  }

  /** Chuyển đổi chế độ Sáng / Tối cho toàn bộ ứng dụng. */
  @FXML
  public void handleToggleTheme() {
    if (themeToggleButton != null) {
      ThemeManager.toggle(themeToggleButton.getScene(), themeToggleButton);
    }
  }

  /** Đăng xuất khỏi phiên hiện tại, xóa session và quay về màn hình Đăng nhập. */
  @FXML
  public void handleLogout() {
    stopPreviewCountdown();
    ClientModel model = ClientModel.getInstance();
    if (model.isConnected()) {
      model.sendRequest(ActionType.LOGOUT.name(), Collections.emptyMap());
    }
    model.clearSession();
    ClientApp.switchScene("login.fxml");
  }

  /** Hiển thị hoặc ẩn thông báo trạng thái an toàn trên JavaFX Application Thread. */
  protected void setStatusMessage(String message) {
    Platform.runLater(() -> {
      if (statusMessageLabel != null) {
        boolean show = message != null && !message.isBlank();
        statusMessageLabel.setText(show ? message : "");
        statusMessageLabel.setVisible(show);
        statusMessageLabel.setManaged(show);
      }
    });
  }

  /** Khóa hoặc mở lại nút Làm mới an toàn trên JavaFX Application Thread. */
  private void setRefreshDisabled(boolean disabled) {
    Platform.runLater(() -> {
      if (refreshButton != null) {
        refreshButton.setDisable(disabled);
      }
    });
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  private static String readString(Map<?, ?> map, String... keys) {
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
  private static BigDecimal readBigDecimal(Map<?, ?> map, String... keys) {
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

  /** Đọc giá trị số nguyên từ Map theo danh sách khóa ưu tiên. */
  private static int readInt(Map<?, ?> map, String... keys) {
    if (map == null) {
      return 0;
    }
    for (String key : keys) {
      Object val = map.get(key);
      if (val instanceof Number num) {
        return num.intValue();
      }
      if (val != null) {
        try {
          return (int) Double.parseDouble(val.toString());
        } catch (NumberFormatException ignored) {
          // Thử khóa tiếp theo
        }
      }
    }
    return 0;
  }
}
