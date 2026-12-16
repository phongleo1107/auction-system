package com.team.auction.model.enums;

/**
 * Mục tiêu: Phân loại danh mục sản phẩm đấu giá.
 * Lý do: Phục vụ ItemFactory tạo đúng subclass và bộ lọc tìm kiếm trên giao diện.
 * Triển khai: Liệt kê ELECTRONICS, ART, VEHICLE, FASHION, COLLECTIBLE và OTHER.
 */
public enum ItemCategory {
  ELECTRONICS,
  ART,
  VEHICLE,
  FASHION,
  COLLECTIBLE,
  OTHER
}
