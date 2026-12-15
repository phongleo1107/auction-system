package com.team.auction.client.util;

import com.team.auction.client.model.ClientModel;
import java.math.BigDecimal;
import java.net.URL;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * Mục tiêu: Xây dựng component thẻ hiển thị từng phiên đấu giá trên lưới Card Grid.
 * Lý do: Tách logic tạo giao diện thẻ khỏi AuctionListController giúp code gọn và dễ tái sử dụng.
 * Triển khai: Tạo VBox mang style .auction-card gồm ảnh, tên, danh mục, giá VNĐ, lượt bid và badge trạng thái.
 */
public final class AuctionCardFactory {

  /** Ngăn khởi tạo lớp tiện ích AuctionCardFactory. */
  private AuctionCardFactory() {}

  /**
   * Mục tiêu: Tạo một thẻ phiên đấu giá JavaFX hoàn chỉnh từ dữ liệu JSON Map.
   * Lý do: Hiển thị trực quan thông tin phiên và bắt sự kiện click để mở Phòng đấu giá.
   * Triển khai: Đọc các trường chuẩn (id, itemName, category, currentPrice, bidCount, status, imageUrl) và gắn onSelect.
   */
  public static VBox createCard(Map<String, Object> auctionData, Consumer<String> onSelect) {
    VBox card = new VBox(8.0);
    card.setPrefWidth(260.0);
    card.setMinWidth(240.0);
    card.setMaxWidth(280.0);
    card.getStyleClass().add("auction-card");

    String auctionId = readString(auctionData, "auctionId", "id");
    String itemName = readString(auctionData, "itemName", "name", "title");
    if (itemName.isBlank()) {
      itemName = "Phiên đấu giá #" + (auctionId.isBlank() ? "?" : auctionId);
    }
    String category = readString(auctionData, "category", "itemCategory");
    String status = readString(auctionData, "status");
    String imageUrl = readString(auctionData, "imageUrl", "imagePath");
    BigDecimal currentPrice = readBigDecimal(auctionData, "currentPrice", "startingPrice");
    int bidCount = readInt(auctionData, "bidCount", "totalBids");

    StackPane imageBox = buildImageBox(imageUrl, itemName, category);

    Label nameLabel = new Label(itemName);
    nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");
    nameLabel.setWrapText(true);
    nameLabel.setMaxWidth(Double.MAX_VALUE);

    Label categoryLabel = new Label(formatCategoryDisplay(category));
    categoryLabel.getStyleClass().add("text-muted");

    Label priceLabel = new Label(MoneyInputFormatter.formatCommaVnd(currentPrice));
    priceLabel.getStyleClass().add("text-price");

    HBox footer = new HBox(8.0);
    footer.setAlignment(Pos.CENTER_LEFT);
    Label bidCountLabel = new Label("Lượt bid: " + bidCount);
    bidCountLabel.getStyleClass().add("text-muted");
    Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);

    Label badgeLabel = new Label(formatStatusDisplay(status));
    badgeLabel.getStyleClass().addAll("badge", resolveStatusBadgeClass(status));

    footer.getChildren().addAll(bidCountLabel, spacer, badgeLabel);
    card.getChildren().addAll(imageBox, nameLabel, categoryLabel, priceLabel, footer);

    if (onSelect != null && !auctionId.isBlank()) {
      card.setOnMouseClicked(event -> onSelect.accept(auctionId));
    }
    return card;
  }

  /** Tạo khung hiển thị ảnh sản phẩm sắc nét (tự nạp ảnh nội bộ theo tên/danh mục nếu Server chưa trả imageUrl). */
  private static StackPane buildImageBox(String imageUrl, String itemName, String category) {
    StackPane box = new StackPane();
    box.setPrefSize(236.0, 140.0);
    box.setMinHeight(140.0);
    box.setMaxHeight(140.0);

    String resolvedUrl = resolveProductImageUrl(imageUrl, null, itemName, category, null);
    if (resolvedUrl != null && !resolvedUrl.isBlank()) {
      try {
        Image img = ProductImageCodec.loadJavaFxImage(resolvedUrl);
        if (img != null && !img.isError()) {
          ImageView iv = new ImageView(img);
          iv.setFitWidth(236.0);
          iv.setFitHeight(140.0);
          iv.setPreserveRatio(true);
          iv.setSmooth(true);
          Rectangle clip = new Rectangle(236.0, 140.0);
          clip.setArcWidth(14.0);
          clip.setArcHeight(14.0);
          box.setClip(clip);
          box.setStyle("-fx-background-color: #ffffff; -fx-background-radius: 8; "
              + "-fx-border-color: #e2e8f0; -fx-border-radius: 8;");
          box.getChildren().add(iv);
          return box;
        }
      } catch (IllegalArgumentException ignored) {
        // Giữ khung nền mặc định nếu URL ảnh không hợp lệ
      }
    }
    box.setStyle("-fx-background-color: #e2e8f0; -fx-background-radius: 8;");
    return box;
  }

  /**
   * Mục tiêu: Xác định URL ảnh sản phẩm hiển thị cho thẻ đấu giá và phòng đấu giá.
   * Lý do: Ưu tiên ảnh do người bán đính kèm; nếu chưa có thì nạp ảnh PNG độ nét cao đóng gói sẵn trong resources.
   * Triển khai: Trả về imageUrl nếu hợp lệ; ngược lại ánh xạ theo từ khóa tên sản phẩm hoặc mã danh mục sang /images/*.png.
   */
  public static String resolveProductImageUrl(String imageUrl, String itemName, String category) {
    return resolveProductImageUrl(imageUrl, null, itemName, category);
  }

  /**
   * Mục tiêu: Xác định URL ảnh sản phẩm theo thứ tự ưu tiên: imageUrl từ Server -> ảnh cục bộ đã chọn -> ảnh đóng gói sẵn.
   * Lý do: Đảm bảo sản phẩm mới đăng từ Seller Dashboard hiển thị đúng ảnh vừa chọn ngay cả khi Server không lưu imageUrl.
   * Triển khai: Kiểm tra imageUrl, tra cứu ClientModel.findLocalItemImage() rồi fallback sang /images/*.png.
   */
  public static String resolveProductImageUrl(
      String imageUrl, String itemId, String itemName, String category) {
    return resolveProductImageUrl(imageUrl, itemId, itemName, category, null);
  }

  /**
   * Mục tiêu: Xác định nguồn ảnh sản phẩm theo thứ tự ưu tiên: imageUrl -> ảnh Base64 nhúng trong description -> cache cục bộ -> ảnh đóng gói sẵn.
   * Lý do: Đảm bảo mọi máy Bidder qua mạng LAN đều hiển thị đúng ảnh sản phẩm do Seller tải lên.
   * Triển khai: Kiểm tra imageUrl, gọi ProductImageCodec.extractImageDataUri(description), tra ClientModel rồi fallback sang /images/*.png.
   */
  public static String resolveProductImageUrl(
      String imageUrl, String itemId, String itemName, String category, String description) {
    if (imageUrl != null && !imageUrl.isBlank()) {
      return imageUrl.trim();
    }
    String embeddedDataUri = ProductImageCodec.extractImageDataUri(description);
    if (embeddedDataUri != null && !embeddedDataUri.isBlank()) {
      return embeddedDataUri;
    }
    String localUri = ClientModel.getInstance().findLocalItemImage(itemId, itemName);
    if (localUri != null && !localUri.isBlank()) {
      return localUri;
    }
    String resourcePath = resolveBundledImagePath(itemName, category);
    if (resourcePath == null) {
      return "";
    }
    URL resource = AuctionCardFactory.class.getResource(resourcePath);
    return resource != null ? resource.toExternalForm() : "";
  }

  /** Ánh xạ tên sản phẩm hoặc danh mục sang đường dẫn ảnh PNG chất lượng cao đóng gói trong resources/images. */
  public static String resolveBundledImagePath(String itemName, String category) {
    String lowerName = itemName != null ? itemName.toLowerCase(Locale.ROOT) : "";
    if (lowerName.contains("camry") || lowerName.contains("toyota")) {
      return "/images/item_camry.png";
    }
    if (lowerName.contains("tranh") || lowerName.contains("sơn dầu") || lowerName.contains("hà nội")) {
      return "/images/item_painting.png";
    }
    if (lowerName.contains("iphone") || lowerName.contains("apple")) {
      return "/images/item_iphone.png";
    }
    String upperCat = category != null ? category.trim().toUpperCase(Locale.ROOT) : "";
    switch (upperCat) {
      case "VEHICLE":
        return "/images/item_camry.png";
      case "ART":
        return "/images/item_painting.png";
      case "ELECTRONICS":
        return "/images/item_iphone.png";
      default:
        return null;
    }
  }

  /**
   * Mục tiêu: Chuyển mã danh mục sản phẩm sang nhãn tiếng Việt hiển thị trên giao diện.
   * Lý do: Đồng nhất tên danh mục trên thẻ sản phẩm, bộ lọc Sidebar và bảng quản lý.
   * Triển khai: Ánh xạ các mã ELECTRONICS, ART, VEHICLE, FASHION, COLLECTIBLE, OTHER.
   */
  public static String formatCategoryDisplay(String category) {
    if (category == null || category.isBlank()) {
      return "Khác";
    }
    switch (category.trim().toUpperCase(Locale.ROOT)) {
      case "ELECTRONICS":
        return "Điện tử";
      case "ART":
        return "Nghệ thuật";
      case "VEHICLE":
        return "Phương tiện";
      case "FASHION":
        return "Thời trang";
      case "COLLECTIBLE":
        return "Sưu tầm";
      default:
        return "Khác";
    }
  }

  /**
   * Mục tiêu: Chuyển mã trạng thái phiên đấu giá sang nhãn tiếng Việt.
   * Lý do: Hiển thị nhất quán 5 trạng thái trên badge thẻ, phòng đấu giá và bảng quản trị.
   * Triển khai: Ánh xạ PENDING, RUNNING, FINISHED, PAID, CANCELED/CANCELLED.
   */
  public static String formatStatusDisplay(String status) {
    if (status == null || status.isBlank()) {
      return "Không rõ";
    }
    switch (status.trim().toUpperCase(Locale.ROOT)) {
      case "PENDING":
        return "Sắp diễn ra";
      case "RUNNING":
        return "Đang diễn ra";
      case "FINISHED":
        return "Đã kết thúc";
      case "PAID":
        return "Đã thanh toán";
      case "CANCELED":
      case "CANCELLED":
        return "Đã huỷ";
      default:
        return status;
    }
  }

  /**
   * Mục tiêu: Trả về tên lớp CSS badge tương ứng với trạng thái phiên đấu giá.
   * Lý do: Phân biệt trực quan màu sắc của từng trạng thái theo style.css.
   * Triển khai: Ánh xạ trạng thái sang badge-running, badge-pending, badge-finished, badge-paid, badge-cancelled.
   */
  public static String resolveStatusBadgeClass(String status) {
    if (status == null || status.isBlank()) {
      return "badge-cancelled";
    }
    switch (status.trim().toUpperCase(Locale.ROOT)) {
      case "RUNNING":
        return "badge-running";
      case "PENDING":
        return "badge-pending";
      case "FINISHED":
        return "badge-finished";
      case "PAID":
        return "badge-paid";
      default:
        return "badge-cancelled";
    }
  }

  /** Đọc chuỗi đầu tiên hợp lệ từ Map theo danh sách khóa ưu tiên. */
  private static String readString(Map<String, Object> map, String... keys) {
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
  private static BigDecimal readBigDecimal(Map<String, Object> map, String... keys) {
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
  private static int readInt(Map<String, Object> map, String... keys) {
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
