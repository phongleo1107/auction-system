package com.team.auction.model;

import java.math.BigDecimal;

/** Lớp cơ sở cho sản phẩm được đưa lên đấu giá. */
public abstract class Item extends Entity {
  private static final long serialVersionUID = 1L;
  private String name;
  private BigDecimal startingPrice;

  /** Tạo sản phẩm rỗng để hoàn thiện ở các nhánh tính năng. */
  protected Item() {}

  /** Trả về tên sản phẩm. */
  public String getName() {
    return name;
  }

  /** Cập nhật tên sản phẩm. */
  public void setName(String name) {
    this.name = name;
  }

  /** Trả về giá khởi điểm. */
  public BigDecimal getStartingPrice() {
    return startingPrice;
  }

  /** Cập nhật giá khởi điểm. */
  public void setStartingPrice(BigDecimal startingPrice) {
    this.startingPrice = startingPrice;
  }
}
