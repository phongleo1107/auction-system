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

  void save(Item item);

  Optional<Item> findById(String id);

  List<Item> findBySellerId(String sellerId);

  List<Item> findAll();

  int count();
}
