package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;

/**
 * Mục tiêu: Đại diện cho sản phẩm thuộc nhóm đồ điện tử.
 * Lý do: Bổ sung thông tin thương hiệu, model và thời gian bảo hành cho thiết bị điện tử.
 * Triển khai: Kế thừa Item với danh mục ELECTRONICS.
 */
public class Electronics extends Item {

  private String brand;
  private String model;
  private int warrantyMonths;

  public Electronics(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition,
      String brand, String model, int warrantyMonths) {
    super(name, description, sellerId, startingPrice, ItemCategory.ELECTRONICS, condition);
    this.brand = brand;
    this.model = model;
    this.warrantyMonths = warrantyMonths;
  }

  public String getBrand() {
    return brand;
  }

  public String getModel() {
    return model;
  }

  public int getWarrantyMonths() {
    return warrantyMonths;
  }
}
