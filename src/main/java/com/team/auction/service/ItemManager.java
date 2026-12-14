package com.team.auction.service;

import com.team.auction.model.entity.Item;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.persistence.dao.InMemoryItemDao;
import com.team.auction.persistence.dao.ItemDao;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Mục tiêu: Singleton quản lý nghiệp vụ sản phẩm đấu giá.
 * Lý do: Tập trung tạo sản phẩm qua ItemFactory và truy vấn sản phẩm của người bán.
 * Triển khai: Dùng ItemDao và ItemFactory để validate, khởi tạo, lưu và tra cứu sản phẩm.
 */
public final class ItemManager {

  private static ItemManager instance;
  private ItemDao itemDao = new InMemoryItemDao();
  private final ConcurrentMap<String, String> itemImages = new ConcurrentHashMap<>();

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
    if (name == null || name.isBlank()) {
      throw new AuctionException("Tên sản phẩm không được để trống");
    }
    if (sellerId == null || sellerId.isBlank()) {
      throw new AuctionException("Mã người bán không được để trống");
    }
    if (startingPrice == null || startingPrice.compareTo(BigDecimal.ZERO) <= 0) {
      throw new AuctionException("Giá khởi điểm phải lớn hơn 0");
    }

    ItemCategory effectiveCategory = category != null ? category : ItemCategory.OTHER;
    ItemCondition effectiveCondition = condition != null ? condition : ItemCondition.USED;
    String trimmedName = name.trim();
    String normalizedDescription = description != null ? description.trim() : "";
    String trimmedSellerId = sellerId.trim();
    Map<String, Object> safeAttributes =
        attributes != null ? attributes : Collections.emptyMap();

    Item item = ItemFactory.createItem(
        effectiveCategory,
        trimmedName,
        normalizedDescription,
        trimmedSellerId,
        startingPrice,
        effectiveCondition,
        safeAttributes);
    itemDao.save(item);
    return item;
  }

  /** Tìm kiếm thông tin sản phẩm theo mã định danh. */
  public Optional<Item> findById(String itemId) {
    if (itemId == null || itemId.isBlank()) {
      return Optional.empty();
    }
    return itemDao.findById(itemId);
  }

  /** Lấy danh sách sản phẩm thuộc về một người bán cụ thể. */
  public List<Item> findBySellerId(String sellerId) {
    if (sellerId == null || sellerId.isBlank()) {
      return List.of();
    }
    return itemDao.findBySellerId(sellerId.trim());
  }

  /** Lấy toàn bộ danh sách sản phẩm hiện có trong hệ thống. */
  public List<Item> findAll() {
    return itemDao.findAll();
  }

  /** Đếm tổng số sản phẩm hiện có trong hệ thống. */
  public int count() {
    return itemDao.count();
  }

  /** Lưu đường dẫn hoặc dữ liệu ảnh gắn với một sản phẩm theo itemId. */
  public void setImageUrl(String itemId, String imageUrl) {
    if (itemId == null || itemId.isBlank()) {
      return;
    }
    if (imageUrl == null || imageUrl.isBlank()) {
      itemImages.remove(itemId.trim());
    } else {
      itemImages.put(itemId.trim(), imageUrl.trim());
    }
  }

  /** Lấy đường dẫn hoặc dữ liệu ảnh gắn với sản phẩm theo itemId nếu có. */
  public String getImageUrl(String itemId) {
    if (itemId == null || itemId.isBlank()) {
      return null;
    }
    return itemImages.get(itemId.trim());
  }

  /** Đặt lại ItemDao và bộ nhớ ảnh về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.itemDao = new InMemoryItemDao();
    this.itemImages.clear();
  }
}
