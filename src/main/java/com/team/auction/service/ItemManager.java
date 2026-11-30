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

  /** Khởi tạo riêng tư phục vụ mô hình Singleton. */
  private ItemManager() {}

  /** Trả về thể hiện duy nhất của ItemManager theo chuẩn Singleton an toàn luồng. */
  public static synchronized ItemManager getInstance() {
    if (instance == null) {
      instance = new ItemManager();
    }
    return instance;
  }

  /** Tiêm ItemDao tùy chỉnh phục vụ kiểm thử hoặc thay đổi tầng lưu trữ. */
  public void setItemDao(ItemDao itemDao) {
    this.itemDao = itemDao;
  }

  /** Tạo mới sản phẩm đấu giá thông qua ItemFactory và lưu vào ItemDao. */
  public Item createItem(ItemCategory category, String name, String description,
      String sellerId, BigDecimal startingPrice, ItemCondition condition,
      Map<String, Object> attributes) {
    throw new UnsupportedOperationException("TODO: Tạo Item bằng ItemFactory và lưu qua ItemDao");
  }

  /** Tìm kiếm thông tin sản phẩm theo mã định danh. */
  public Optional<Item> findById(String itemId) {
    return itemDao.findById(itemId);
  }

  /** Lấy danh sách sản phẩm thuộc về một người bán cụ thể. */
  public List<Item> findBySellerId(String sellerId) {
    return itemDao.findBySellerId(sellerId);
  }

  /** Đếm tổng số sản phẩm hiện có trong hệ thống. */
  public int count() {
    return itemDao.count();
  }

  /** Đặt lại ItemDao về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.itemDao = new InMemoryItemDao();
  }
}
