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

  private ItemFactory() {}

  /**
   * Mục tiêu: Tạo một đối tượng Item cụ thể theo danh mục và thuộc tính đi kèm.
   * Lý do: Chuẩn hóa việc tạo sản phẩm từ dữ liệu đầu vào của người bán hoặc DataSeeder.
   * Triển khai: TODO switch theo category và đọc các thuộc tính tùy chọn từ map attributes.
   */
  public static Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes) {
    throw new UnsupportedOperationException("TODO: Tạo Item theo ItemCategory trong ItemFactory");
  }
}
