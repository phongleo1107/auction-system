package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.factory.ItemFactory;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mục tiêu: Đại diện cho sản phẩm thuộc nhóm tác phẩm nghệ thuật.
 * Lý do: Bổ sung thông tin tác giả, năm sáng tác và chất liệu.
 * Triển khai: Kế thừa Item với danh mục ART.
 */
public class Art extends Item {

  private String artist;
  private int yearCreated;
  private String medium;

  /** Khởi tạo tác phẩm nghệ thuật với thông tin sản phẩm, tác giả, năm sáng tác và chất liệu. */
  public Art(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCondition condition,
      String artist, int yearCreated, String medium) {
    super(name, description, sellerId, startingPrice, ItemCategory.ART, condition);
    this.artist = artist;
    this.yearCreated = yearCreated;
    this.medium = medium;
  }

  /** Lấy tên tác giả của tác phẩm nghệ thuật. */
  public String getArtist() {
    return artist;
  }

  /** Lấy năm sáng tác của tác phẩm nghệ thuật. */
  public int getYearCreated() {
    return yearCreated;
  }

  /** Lấy chất liệu của tác phẩm nghệ thuật. */
  public String getMedium() {
    return medium;
  }

  /** Trả về bản đồ thuộc tính đặc thù bất biến (artist, yearCreated, medium) của tác phẩm nghệ thuật. */
  @Override
  public Map<String, Object> getSpecificAttributes() {
    Map<String, Object> attrs = new LinkedHashMap<>();
    attrs.put(ItemFactory.ATTR_ARTIST, artist);
    attrs.put(ItemFactory.ATTR_YEAR_CREATED, yearCreated);
    attrs.put(ItemFactory.ATTR_MEDIUM, medium);
    return Collections.unmodifiableMap(attrs);
  }

  /** Trả về chuỗi tóm tắt thông tin tác giả, năm sáng tác và chất liệu của tác phẩm nghệ thuật. */
  @Override
  public String getSpecificationSummary() {
    return "Tác giả: " + artist + " | Năm sáng tác: " + yearCreated + " | Chất liệu: " + medium;
  }
}
