package com.team.auction.model.factory;

import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.OtherItem;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Mục tiêu: Áp dụng Factory Method để khởi tạo đúng lớp con của Item theo danh mục.
 * Lý do: Tách logic kiểm tra đầu vào và khởi tạo sản phẩm khỏi tầng Service.
 * Triển khai: Validate tham số chung, hỗ trợ OTHER (OtherItem); ELECTRONICS, ART, VEHICLE sẽ bổ sung tiếp.
 */
public final class ItemFactory {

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

    return switch (category) {
      case OTHER -> new OtherItem(
          cleanName, cleanDesc, cleanSellerId, startingPrice, resolvedCondition);
      case ELECTRONICS, ART, VEHICLE -> throw new UnsupportedOperationException(
          "TODO: Tạo Item cho danh mục " + category + " trong ItemFactory");
    };
  }
}
