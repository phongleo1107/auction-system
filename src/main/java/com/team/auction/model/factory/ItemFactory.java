package com.team.auction.model.factory;

import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Collectible;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Fashion;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.OtherItem;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Mục tiêu: Áp dụng Factory Method để khởi tạo đúng lớp con của Item theo danh mục.
 * Lý do: Tách logic khởi tạo sản phẩm và chốt hợp đồng khóa attributes rõ ràng cho Controller/Client.
 * Triển khai: Công khai hằng số khóa ATTR_*, bảng khóa theo 6 ItemCategory và phân nhánh tạo Electronics, Art, Vehicle, Fashion, Collectible, OtherItem.
 *
 * <p>Hợp đồng khóa {@code attributes} theo từng {@link ItemCategory}:
 * <ul>
 *   <li>{@link ItemCategory#ELECTRONICS}: {@code brand} (String, mặc định "Chưa rõ"),
 *       {@code model} (String, mặc định "Chưa rõ"),
 *       {@code warrantyMonths} (int &gt;= 0, mặc định 0).</li>
 *   <li>{@link ItemCategory#ART}: {@code artist} (String, mặc định "Chưa rõ"),
 *       {@code yearCreated} (int &gt;= 0, chấp nhận khóa dự phòng {@code year}, mặc định năm hiện tại),
 *       {@code medium} (String, mặc định "Chưa rõ").</li>
 *   <li>{@link ItemCategory#VEHICLE}: {@code make} (String, chấp nhận khóa dự phòng {@code brand}, mặc định "Chưa rõ"),
 *       {@code model} (String, mặc định "Chưa rõ"),
 *       {@code year} (int &gt;= 0, mặc định năm hiện tại),
 *       {@code mileageKm} (int &gt;= 0, mặc định 0).</li>
 *   <li>{@link ItemCategory#FASHION}: {@code brand} (String, mặc định "Chưa rõ"),
 *       {@code size} (String, mặc định "Chưa rõ"),
 *       {@code material} (String, chấp nhận khóa dự phòng {@code medium}, mặc định "Chưa rõ").</li>
 *   <li>{@link ItemCategory#COLLECTIBLE}: {@code origin} (String, mặc định "Chưa rõ"),
 *       {@code year} (int &gt;= 0, chấp nhận khóa dự phòng {@code yearCreated}, mặc định năm hiện tại),
 *       {@code rarity} (String, mặc định "Chưa rõ").</li>
 *   <li>{@link ItemCategory#OTHER}: không yêu cầu khóa riêng trong {@code attributes}.</li>
 * </ul>
 */
public final class ItemFactory {

  /** Khóa thuộc tính thương hiệu (ELECTRONICS, FASHION; khóa dự phòng cho make ở VEHICLE). */
  public static final String ATTR_BRAND = "brand";

  /** Khóa thuộc tính mẫu mã/dòng sản phẩm (ELECTRONICS, VEHICLE). */
  public static final String ATTR_MODEL = "model";

  /** Khóa thuộc tính số tháng bảo hành không âm (ELECTRONICS, mặc định 0). */
  public static final String ATTR_WARRANTY_MONTHS = "warrantyMonths";

  /** Khóa thuộc tính tên nghệ sĩ/tác giả (ART). */
  public static final String ATTR_ARTIST = "artist";

  /** Khóa thuộc tính năm sáng tác không âm (ART; dự phòng khóa year, mặc định năm hiện tại). */
  public static final String ATTR_YEAR_CREATED = "yearCreated";

  /** Khóa thuộc tính chất liệu tác phẩm (ART; dự phòng cho material ở FASHION). */
  public static final String ATTR_MEDIUM = "medium";

  /** Khóa thuộc tính hãng sản xuất phương tiện (VEHICLE; dự phòng khóa brand). */
  public static final String ATTR_MAKE = "make";

  /** Khóa thuộc tính năm sản xuất/phát hành không âm (VEHICLE, COLLECTIBLE; dự phòng cho yearCreated ở ART). */
  public static final String ATTR_YEAR = "year";

  /** Khóa thuộc tính số km đã đi không âm (VEHICLE, mặc định 0). */
  public static final String ATTR_MILEAGE_KM = "mileageKm";

  /** Khóa thuộc tính kích cỡ trang phục/phụ kiện (FASHION). */
  public static final String ATTR_SIZE = "size";

  /** Khóa thuộc tính chất liệu thời trang (FASHION; dự phòng khóa medium). */
  public static final String ATTR_MATERIAL = "material";

  /** Khóa thuộc tính nguồn gốc/xuất xứ vật phẩm sưu tầm (COLLECTIBLE). */
  public static final String ATTR_ORIGIN = "origin";

  /** Khóa thuộc tính độ hiếm/phiên bản vật phẩm sưu tầm (COLLECTIBLE). */
  public static final String ATTR_RARITY = "rarity";

  /** Khóa tùy chọn chứa đường dẫn hoặc Data URI ảnh sản phẩm trong attributes. */
  public static final String ATTR_IMAGE_URL = "imageUrl";

  private static final String DEFAULT_TEXT = "Chưa rõ";

  private static final Map<ItemCategory, List<String>> SUPPORTED_ATTRIBUTE_KEYS = Map.of(
      ItemCategory.ELECTRONICS, List.of(ATTR_BRAND, ATTR_MODEL, ATTR_WARRANTY_MONTHS),
      ItemCategory.ART, List.of(ATTR_ARTIST, ATTR_YEAR_CREATED, ATTR_MEDIUM),
      ItemCategory.VEHICLE, List.of(ATTR_MAKE, ATTR_MODEL, ATTR_YEAR, ATTR_MILEAGE_KM),
      ItemCategory.FASHION, List.of(ATTR_BRAND, ATTR_SIZE, ATTR_MATERIAL),
      ItemCategory.COLLECTIBLE, List.of(ATTR_ORIGIN, ATTR_YEAR, ATTR_RARITY),
      ItemCategory.OTHER, List.of());

  /** Ngăn khởi tạo thể hiện của lớp tiện ích ItemFactory. */
  private ItemFactory() {}

  /** Trả về bảng hợp đồng bất biến các khóa attributes chính thức theo từng danh mục sản phẩm. */
  public static Map<ItemCategory, List<String>> getSupportedAttributeKeys() {
    return SUPPORTED_ATTRIBUTE_KEYS;
  }

  /** Trả về danh sách bất biến các khóa attributes chính thức của một danh mục sản phẩm cụ thể. */
  public static List<String> getSupportedAttributeKeys(ItemCategory category) {
    if (category == null) {
      throw new IllegalArgumentException("Danh mục sản phẩm không được để trống");
    }
    return SUPPORTED_ATTRIBUTE_KEYS.getOrDefault(category, List.of());
  }

  /** Tạo đối tượng Item cụ thể theo danh mục sản phẩm và bản đồ thuộc tính đi kèm. */
  public static Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes) {
    return createItem(category, name, description, sellerId, startingPrice, condition, attributes, null);
  }

  /** Tạo đối tượng Item cụ thể theo danh mục sản phẩm, bản đồ thuộc tính và đường dẫn/Data URI ảnh. */
  public static Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes, String imageUrl) {
    if (category == null) {
      throw new IllegalArgumentException("Danh mục sản phẩm không được để trống");
    }
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Tên sản phẩm không được để trống");
    }
    if (sellerId == null || sellerId.isBlank()) {
      throw new IllegalArgumentException("Mã người bán không được để trống");
    }
    if (startingPrice == null || startingPrice.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("Giá khởi điểm phải lớn hơn 0");
    }

    String cleanName = name.trim();
    String cleanDesc = description != null ? description.trim() : "";
    String cleanSellerId = sellerId.trim();
    ItemCondition resolvedCondition = condition != null ? condition : ItemCondition.NEW;
    Map<String, Object> attrs = attributes != null ? attributes : Map.of();
    int currentYear = LocalDate.now().getYear();

    Item item = switch (category) {
      case ELECTRONICS -> new Electronics(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, ATTR_BRAND, DEFAULT_TEXT),
          readString(attrs, ATTR_MODEL, DEFAULT_TEXT),
          readNonNegativeInt(attrs, ATTR_WARRANTY_MONTHS, 0));
      case ART -> new Art(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, ATTR_ARTIST, DEFAULT_TEXT),
          readNonNegativeInt(attrs, ATTR_YEAR_CREATED,
              readNonNegativeInt(attrs, ATTR_YEAR, currentYear)),
          readString(attrs, ATTR_MEDIUM, DEFAULT_TEXT));
      case VEHICLE -> new Vehicle(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, ATTR_MAKE, readString(attrs, ATTR_BRAND, DEFAULT_TEXT)),
          readString(attrs, ATTR_MODEL, DEFAULT_TEXT),
          readNonNegativeInt(attrs, ATTR_YEAR, currentYear),
          readNonNegativeInt(attrs, ATTR_MILEAGE_KM, 0));
      case FASHION -> new Fashion(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, ATTR_BRAND, DEFAULT_TEXT),
          readString(attrs, ATTR_SIZE, DEFAULT_TEXT),
          readString(attrs, ATTR_MATERIAL, readString(attrs, ATTR_MEDIUM, DEFAULT_TEXT)));
      case COLLECTIBLE -> new Collectible(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, ATTR_ORIGIN, DEFAULT_TEXT),
          readNonNegativeInt(attrs, ATTR_YEAR,
              readNonNegativeInt(attrs, ATTR_YEAR_CREATED, currentYear)),
          readString(attrs, ATTR_RARITY, DEFAULT_TEXT));
      case OTHER -> new OtherItem(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition);
    };

    String resolvedImageUrl = (imageUrl != null && !imageUrl.isBlank())
        ? imageUrl.trim()
        : readString(attrs, ATTR_IMAGE_URL, null);
    if (resolvedImageUrl != null) {
      item.setImageUrl(resolvedImageUrl);
    }
    return item;
  }

  /** Đọc chuỗi thuộc tính tùy chọn từ map hoặc trả về giá trị mặc định nếu thiếu. */
  private static String readString(Map<String, Object> attrs, String key, String defaultValue) {
    Object value = attrs.get(key);
    if (value == null) {
      return defaultValue;
    }
    String text = value.toString().trim();
    return text.isEmpty() ? defaultValue : text;
  }

  /** Đọc số nguyên không âm từ map thuộc tính, hỗ trợ cả kiểu Number và String từ JSON. */
  private static int readNonNegativeInt(Map<String, Object> attrs, String key, int defaultValue) {
    Object value = attrs.get(key);
    if (value == null) {
      return defaultValue;
    }
    int parsed;
    if (value instanceof Number number) {
      parsed = number.intValue();
    } else {
      String text = value.toString().trim();
      if (text.isEmpty()) {
        return defaultValue;
      }
      try {
        parsed = new BigDecimal(text).intValueExact();
      } catch (NumberFormatException | ArithmeticException e) {
        throw new IllegalArgumentException("Thuộc tính số không hợp lệ cho " + key + ": " + value);
      }
    }
    if (parsed < 0) {
      throw new IllegalArgumentException("Thuộc tính " + key + " không được âm");
    }
    return parsed;
  }
}
