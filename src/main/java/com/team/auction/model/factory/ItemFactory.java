package com.team.auction.model.factory;

import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.OtherItem;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Mục tiêu: Áp dụng Factory Method để khởi tạo đúng lớp con của Item theo danh mục.
 * Lý do: Tách logic khởi tạo sản phẩm và trích xuất thuộc tính đặc thù khỏi tầng Service.
 * Triển khai: Phân nhánh đầy đủ theo ItemCategory tạo Electronics, Art, Vehicle hoặc OtherItem.
 */
public final class ItemFactory {

  private static final String DEFAULT_TEXT = "Chưa rõ";

  /** Ngăn khởi tạo thể hiện của lớp tiện ích ItemFactory. */
  private ItemFactory() {}

  /** Tạo đối tượng Item cụ thể theo danh mục sản phẩm và bản đồ thuộc tính đi kèm. */
  public static Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes) {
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

    return switch (category) {
      case ELECTRONICS -> new Electronics(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, "brand", DEFAULT_TEXT),
          readString(attrs, "model", DEFAULT_TEXT),
          readNonNegativeInt(attrs, "warrantyMonths", 0));
      case ART -> new Art(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, "artist", DEFAULT_TEXT),
          readNonNegativeInt(attrs, "yearCreated",
              readNonNegativeInt(attrs, "year", currentYear)),
          readString(attrs, "medium", DEFAULT_TEXT));
      case VEHICLE -> new Vehicle(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition,
          readString(attrs, "make", readString(attrs, "brand", DEFAULT_TEXT)),
          readString(attrs, "model", DEFAULT_TEXT),
          readNonNegativeInt(attrs, "year", currentYear),
          readNonNegativeInt(attrs, "mileageKm", 0));
      case OTHER -> new OtherItem(
          cleanName,
          cleanDesc,
          cleanSellerId,
          startingPrice,
          resolvedCondition);
    };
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
