package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.factory.ItemFactory;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mục tiêu: Đại diện cho sản phẩm thuộc nhóm đồ sưu tầm, cổ vật và phiên bản giới hạn.
 * Lý do: Bổ sung thông tin xuất xứ, năm phát hành/niên đại và độ hiếm cho vật phẩm sưu tầm trên giao diện đấu giá.
 * Triển khai: Kế thừa Item với danh mục cố định COLLECTIBLE.
 */
public class Collectible extends Item {

  private String origin;
  private int year;
  private String rarity;

  /** Khởi tạo vật phẩm sưu tầm với thông tin chung, xuất xứ, năm phát hành và độ hiếm. */
  public Collectible(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition,
      String origin, int year, String rarity) {
    super(name, description, sellerId, startingPrice, ItemCategory.COLLECTIBLE, condition);
    this.origin = origin;
    this.year = year;
    this.rarity = rarity;
  }

  /** Lấy nguồn gốc/xuất xứ của vật phẩm sưu tầm. */
  public String getOrigin() {
    return origin;
  }

  /** Lấy năm phát hành hoặc niên đại của vật phẩm sưu tầm. */
  public int getYear() {
    return year;
  }

  /** Lấy mức độ hiếm hoặc thông tin phiên bản của vật phẩm sưu tầm. */
  public String getRarity() {
    return rarity;
  }

  /** Trả về bản đồ thuộc tính đặc thù bất biến (origin, year, rarity) của vật phẩm sưu tầm. */
  @Override
  public Map<String, Object> getSpecificAttributes() {
    Map<String, Object> attrs = new LinkedHashMap<>();
    attrs.put(ItemFactory.ATTR_ORIGIN, origin);
    attrs.put(ItemFactory.ATTR_YEAR, year);
    attrs.put(ItemFactory.ATTR_RARITY, rarity);
    return Collections.unmodifiableMap(attrs);
  }

  /** Trả về chuỗi tóm tắt xuất xứ, năm phát hành và độ hiếm của vật phẩm sưu tầm. */
  @Override
  public String getSpecificationSummary() {
    return "Xuất xứ: " + origin + " | Năm: " + year + " | Độ hiếm: " + rarity;
  }
}
