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

  @Override
  public void save(Item item) {
    throw new UnsupportedOperationException("TODO: Lưu Item vào InMemoryItemDao");
  }

  @Override
  public Optional<Item> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  @Override
  public List<Item> findBySellerId(String sellerId) {
    throw new UnsupportedOperationException("TODO: Lọc Item theo sellerId");
  }

  @Override
  public List<Item> findAll() {
    return List.copyOf(storage.values());
  }

  @Override
  public int count() {
    return storage.size();
  }
}
