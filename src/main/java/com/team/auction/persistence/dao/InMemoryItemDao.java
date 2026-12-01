package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Item;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ Item trong bộ nhớ RAM bằng ConcurrentHashMap.
 * Lý do: Lưu trữ sản phẩm nhanh gọn, an toàn khi nhiều luồng truy cập.
 * Triển khai: TODO hoàn thiện save và findBySellerId.
 */
public class InMemoryItemDao implements ItemDao {

  private final Map<String, Item> storage = new ConcurrentHashMap<>();

  /** Lưu mới hoặc cập nhật sản phẩm đấu giá vào bộ nhớ. */
  @Override
  public void save(Item item) {
    throw new UnsupportedOperationException("TODO: Lưu Item vào InMemoryItemDao");
  }

  /** Tìm sản phẩm trong bộ nhớ theo mã định danh. */
  @Override
  public Optional<Item> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  /** Lọc danh sách sản phẩm theo mã người bán. */
  @Override
  public List<Item> findBySellerId(String sellerId) {
    throw new UnsupportedOperationException("TODO: Lọc Item theo sellerId");
  }

  /** Trả về bản sao danh sách toàn bộ sản phẩm đang lưu. */
  @Override
  public List<Item> findAll() {
    return List.copyOf(storage.values());
  }

  /** Đếm số lượng sản phẩm hiện có trong bộ nhớ. */
  @Override
  public int count() {
    return storage.size();
  }
}
