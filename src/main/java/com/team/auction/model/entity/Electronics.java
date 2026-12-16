package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.factory.ItemFactory;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mục tiêu: Đại diện cho sản phẩm thuộc nhóm đồ điện tử.
 * Lý do: Bổ sung thông tin thương hiệu, model và thời gian bảo hành cho thiết bị điện tử.
 * Triển khai: Kế thừa Item với danh mục ELECTRONICS.
 */
public class Electronics extends Item {

  private String brand;
  private String model;
  private int warrantyMonths;

  /** Khởi tạo sản phẩm điện tử với thông tin chung, thương hiệu, model và thời gian bảo hành. */
  public Electronics(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition,
      String brand, String model, int warrantyMonths) {
    super(name, description, sellerId, startingPrice, ItemCategory.ELECTRONICS, condition);
    this.brand = brand;
    this.model = model;
    this.warrantyMonths = warrantyMonths;
  }

  /** Lấy tên thương hiệu của thiết bị điện tử. */
  public String getBrand() {
    return brand;
  }

  /** Lấy mã model của thiết bị điện tử. */
  public String getModel() {
    return model;
  }

  /** Lấy số tháng bảo hành của thiết bị điện tử. */
  public int getWarrantyMonths() {
    return warrantyMonths;
  }

  /** Trả về bản đồ thuộc tính đặc thù bất biến (brand, model, warrantyMonths) của thiết bị điện tử. */
  @Override
  public Map<String, Object> getSpecificAttributes() {
    Map<String, Object> attrs = new LinkedHashMap<>();
    attrs.put(ItemFactory.ATTR_BRAND, brand);
    attrs.put(ItemFactory.ATTR_MODEL, model);
    attrs.put(ItemFactory.ATTR_WARRANTY_MONTHS, warrantyMonths);
    return Collections.unmodifiableMap(attrs);
  }

  /** Trả về chuỗi tóm tắt thông số kỹ thuật của thiết bị điện tử. */
  @Override
  public String getSpecificationSummary() {
    return "Thương hiệu: " + brand + " | Mẫu mã: " + model
        + " | Bảo hành: " + warrantyMonths + " tháng";
  }
}
