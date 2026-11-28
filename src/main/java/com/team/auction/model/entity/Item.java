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

  protected Item() {
    super();
  }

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

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public String getSellerId() {
    return sellerId;
  }

  public void setSellerId(String sellerId) {
    this.sellerId = sellerId;
  }

  public BigDecimal getStartingPrice() {
    return startingPrice;
  }

  public void setStartingPrice(BigDecimal startingPrice) {
    this.startingPrice = startingPrice;
  }

  public ItemCategory getCategory() {
    return category;
  }

  public ItemCondition getCondition() {
    return condition;
  }
}
