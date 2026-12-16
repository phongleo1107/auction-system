package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.factory.ItemFactory;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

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

  /** Trả về bản đồ thuộc tính đặc thù bất biến (brand, size, material) của sản phẩm thời trang. */
  @Override
  public Map<String, Object> getSpecificAttributes() {
    Map<String, Object> attrs = new LinkedHashMap<>();
    attrs.put(ItemFactory.ATTR_BRAND, brand);
    attrs.put(ItemFactory.ATTR_SIZE, size);
    attrs.put(ItemFactory.ATTR_MATERIAL, material);
    return Collections.unmodifiableMap(attrs);
  }

  /** Trả về chuỗi tóm tắt thương hiệu, kích cỡ và chất liệu của sản phẩm thời trang. */
  @Override
  public String getSpecificationSummary() {
    return "Thương hiệu: " + brand + " | Kích cỡ: " + size + " | Chất liệu: " + material;
  }
}
