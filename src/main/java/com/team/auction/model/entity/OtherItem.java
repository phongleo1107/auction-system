package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;

/**
 * Mục tiêu: Đại diện cho các sản phẩm không thuộc Electronics, Art hoặc Vehicle.
 * Lý do: Hỗ trợ người bán đăng đa dạng loại hàng hóa với danh mục OTHER.
 * Triển khai: Kế thừa Item với danh mục OTHER.
 */
public class OtherItem extends Item {

  /** Khởi tạo sản phẩm thuộc danh mục khác với thông tin cơ bản của sản phẩm. */
  public OtherItem(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition) {
    super(name, description, sellerId, startingPrice, ItemCategory.OTHER, condition);
  }
}
