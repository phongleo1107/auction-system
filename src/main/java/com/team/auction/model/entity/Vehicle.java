package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;

/**
 * Mục tiêu: Đại diện cho sản phẩm thuộc nhóm phương tiện giao thông.
 * Lý do: Bổ sung thông tin hãng xe, dòng xe, năm sản xuất và số km đã đi.
 * Triển khai: Kế thừa Item với danh mục VEHICLE.
 */
public class Vehicle extends Item {

  private String make;
  private String model;
  private int year;
  private int mileageKm;

  /** Khởi tạo sản phẩm phương tiện với thông tin chung, hãng xe, dòng xe, năm sản xuất và số km đã đi. */
  public Vehicle(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition,
      String make, String model, int year, int mileageKm) {
    super(name, description, sellerId, startingPrice, ItemCategory.VEHICLE, condition);
    this.make = make;
    this.model = model;
    this.year = year;
    this.mileageKm = mileageKm;
  }

  /** Lấy tên hãng sản xuất phương tiện. */
  public String getMake() {
    return make;
  }

  /** Lấy tên dòng xe của phương tiện. */
  public String getModel() {
    return model;
  }

  /** Lấy năm sản xuất của phương tiện. */
  public int getYear() {
    return year;
  }

  /** Lấy số km đã đi của phương tiện. */
  public int getMileageKm() {
    return mileageKm;
  }
}
