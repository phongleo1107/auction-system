package com.team.auction.model.factory;

import com.team.auction.model.entity.Item;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Mục tiêu: Áp dụng Factory Method để khởi tạo đúng lớp con của Item theo danh mục.
 * Lý do: Tách logic khởi tạo sản phẩm khỏi tầng Service.
 * Triển khai: TODO tạo Electronics, Art, Vehicle hoặc OtherItem dựa trên ItemCategory và attributes.
 */
public final class ItemFactory {

  /** Ngăn khởi tạo thể hiện của lớp tiện ích ItemFactory. */
  private ItemFactory() {}

  /** Tạo đối tượng Item cụ thể theo danh mục sản phẩm và bản đồ thuộc tính đi kèm. */
  public static Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes) {
    throw new UnsupportedOperationException("TODO: Tạo Item theo ItemCategory trong ItemFactory");
  }
}
