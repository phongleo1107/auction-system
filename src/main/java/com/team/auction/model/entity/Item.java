package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;

/**
 * Mục tiêu: Lớp trừu tượng đại diện cho sản phẩm mang ra đấu giá.
 * Lý do: Chia sẻ các thuộc tính chung của mọi sản phẩm và hỗ trợ đa hình theo danh mục.
 * Triển khai: Lưu tên, mô tả, mã người bán, giá khởi điểm, danh mục và tình trạng sản phẩm.
 */
public abstract class Item extends Entity {

  protected String name;
  protected String description;
  protected String sellerId;
  protected BigDecimal startingPrice;
  protected ItemCategory category;
  protected ItemCondition condition;

  /** Khởi tạo sản phẩm rỗng với định danh mặc định. */
  protected Item() {
    super();
  }

  /** Khởi tạo sản phẩm với đầy đủ thông tin cơ bản, danh mục và tình trạng. */
  protected Item(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCategory category, ItemCondition condition) {
    super();
    this.name = name;
    this.description = description;
    this.sellerId = sellerId;
    this.startingPrice = startingPrice;
    this.category = category;
    this.condition = condition;
  }

  /** Lấy tên của sản phẩm đấu giá. */
  public String getName() {
    return name;
  }

  /** Cập nhật tên của sản phẩm đấu giá. */
  public void setName(String name) {
    this.name = name;
  }

  /** Lấy mô tả chi tiết của sản phẩm. */
  public String getDescription() {
    return description;
  }

  /** Cập nhật mô tả chi tiết của sản phẩm. */
  public void setDescription(String description) {
    this.description = description;
  }

  /** Lấy mã người bán sở hữu sản phẩm. */
  public String getSellerId() {
    return sellerId;
  }

  /** Cập nhật mã người bán sở hữu sản phẩm. */
  public void setSellerId(String sellerId) {
    this.sellerId = sellerId;
  }

  /** Lấy giá khởi điểm của sản phẩm. */
  public BigDecimal getStartingPrice() {
    return startingPrice;
  }

  /** Cập nhật giá khởi điểm của sản phẩm. */
  public void setStartingPrice(BigDecimal startingPrice) {
    this.startingPrice = startingPrice;
  }

  /** Lấy danh mục phân loại của sản phẩm. */
  public ItemCategory getCategory() {
    return category;
  }

  /** Lấy tình trạng vật lý của sản phẩm. */
  public ItemCondition getCondition() {
    return condition;
  }
}
