package com.team.auction.service;

import com.team.auction.model.entity.Item;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.persistence.dao.InMemoryItemDao;
import com.team.auction.persistence.dao.ItemDao;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Mục tiêu: Singleton quản lý nghiệp vụ sản phẩm đấu giá.
 * Lý do: Tập trung tạo sản phẩm qua ItemFactory và truy vấn sản phẩm của người bán.
 * Triển khai: TODO sử dụng ItemDao và ItemFactory.
 */
public final class ItemManager {

  private static ItemManager instance;
  private ItemDao itemDao = new InMemoryItemDao();

  private ItemManager() {}

  public static synchronized ItemManager getInstance() {
    if (instance == null) {
      instance = new ItemManager();
    }
    return instance;
  }

  public void setItemDao(ItemDao itemDao) {
    this.itemDao = itemDao;
  }

  public Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes) {
    throw new UnsupportedOperationException("TODO: Tạo Item bằng ItemFactory và lưu qua ItemDao");
  }

  public Optional<Item> findById(String itemId) {
    return itemDao.findById(itemId);
  }

  public List<Item> findBySellerId(String sellerId) {
    return itemDao.findBySellerId(sellerId);
  }

  public int count() {
    return itemDao.count();
  }

  public synchronized void reset() {
    this.itemDao = new InMemoryItemDao();
  }
}
