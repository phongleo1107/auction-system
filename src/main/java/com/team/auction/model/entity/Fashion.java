package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;

/**
 * Mục tiêu: Đại diện cho sản phẩm thuộc nhóm thời trang và phụ kiện.
 * Lý do: Bổ sung thông tin thương hiệu, kích cỡ và chất liệu cho mặt hàng thời trang trên giao diện đấu giá.
 * Triển khai: Kế thừa Item với danh mục cố định FASHION.
 */
public class Fashion extends Item {

  private String brand;
  private String size;
  private String material;

  /** Khởi tạo sản phẩm thời trang với thông tin chung, thương hiệu, kích cỡ và chất liệu. */
  public Fashion(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition,
      String brand, String size, String material) {
    super(name, description, sellerId, startingPrice, ItemCategory.FASHION, condition);
    this.brand = brand;
    this.size = size;
    this.material = material;
  }

  /** Lấy tên thương hiệu của sản phẩm thời trang. */
  public String getBrand() {
    return brand;
  }

  /** Lấy kích cỡ của sản phẩm thời trang. */
  public String getSize() {
    return size;
  }

  /** Lấy chất liệu của sản phẩm thời trang. */
  public String getMaterial() {
    return material;
  }
}
