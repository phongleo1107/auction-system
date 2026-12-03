package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Item;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ Item trong bộ nhớ RAM bằng ConcurrentHashMap.
 * Lý do: Lưu trữ sản phẩm nhanh gọn, an toàn khi nhiều luồng truy cập.
 * Triển khai: Lưu theo itemId trong ConcurrentHashMap và lọc danh sách bất biến theo sellerId.
 */
public class InMemoryItemDao implements ItemDao {

  private final Map<String, Item> storage = new ConcurrentHashMap<>();

  /** Lưu mới hoặc cập nhật sản phẩm đấu giá vào bộ nhớ. */
  @Override
  public void save(Item item) {
    Objects.requireNonNull(item, "item không được null");
    Objects.requireNonNull(item.getId(), "item.id không được null");
    storage.put(item.getId(), item);
  }

  /** Tìm sản phẩm trong bộ nhớ theo mã định danh. */
  @Override
  public Optional<Item> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  /** Lọc danh sách sản phẩm theo mã người bán. */
  @Override
  public List<Item> findBySellerId(String sellerId) {
    if (sellerId == null || sellerId.isBlank()) {
      return List.of();
    }
    return storage.values().stream()
        .filter(item -> sellerId.equals(item.getSellerId()))
        .toList();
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
