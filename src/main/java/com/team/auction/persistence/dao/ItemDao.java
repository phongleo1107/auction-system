package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Item;
import java.util.List;
import java.util.Optional;

/**
 * Mục tiêu: Định nghĩa hợp đồng truy xuất dữ liệu sản phẩm đấu giá.
 * Lý do: Tách biệt logic quản lý sản phẩm khỏi cách lưu trữ.
 * Triển khai: Khai báo các thao tác lưu, tìm theo ID và tìm theo người bán.
 */
public interface ItemDao {

  /** Lưu mới hoặc cập nhật thông tin sản phẩm đấu giá. */
  void save(Item item);

  /** Tìm sản phẩm theo mã định danh. */
  Optional<Item> findById(String id);

  /** Lấy danh sách sản phẩm thuộc về một người bán. */
  List<Item> findBySellerId(String sellerId);

  /** Lấy toàn bộ danh sách sản phẩm hiện có. */
  List<Item> findAll();

  /** Đếm tổng số sản phẩm. */
  int count();
}
