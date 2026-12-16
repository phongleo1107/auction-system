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

  /** Cập nhật tên, mô tả và thuộc tính riêng của sản phẩm thuộc quyền sở hữu của người bán. */
  public Item updateItem(String itemId, String sellerId, String name, String description,
      Map<String, Object> attributes) {
    if (itemId == null || itemId.isBlank()) {
      throw new AuctionException("Mã sản phẩm không được để trống");
    }
    if (sellerId == null || sellerId.isBlank()) {
      throw new AuctionException("Mã người bán không được để trống");
    }
    if (name == null || name.isBlank()) {
      throw new AuctionException("Tên sản phẩm không được để trống");
    }

    Item existing = itemDao.findById(itemId.trim())
        .orElseThrow(() -> new AuctionException("Không tìm thấy sản phẩm: " + itemId));
    if (!sellerId.trim().equals(existing.getSellerId())) {
      throw new com.team.auction.model.exception.AuthenticationException(
          "Bạn không có quyền chỉnh sửa sản phẩm này");
    }

    String trimmedName = name.trim();
    String normalizedDescription = description != null ? description.trim() : "";
    Map<String, Object> safeAttributes =
        attributes != null ? attributes : Collections.emptyMap();
    String effectiveImageUrl = existing.getImageUrl() != null
        ? existing.getImageUrl()
        : getImageUrl(existing.getId());

    Item updated = ItemFactory.createItem(
        existing.getCategory(),
        trimmedName,
        normalizedDescription,
        existing.getSellerId(),
        existing.getStartingPrice(),
        existing.getCondition(),
        safeAttributes,
        effectiveImageUrl);
    updated.setId(existing.getId());
    if (existing.getCreatedAt() != null) {
      updated.setCreatedAt(existing.getCreatedAt());
    }
    itemDao.save(updated);
    return updated;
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

  /** Lưu đường dẫn hoặc dữ liệu ảnh gắn với một sản phẩm theo itemId và đồng bộ xuống ItemDao. */
  public void setImageUrl(String itemId, String imageUrl) {
    if (itemId == null || itemId.isBlank()) {
      return;
    }
    String cleanId = itemId.trim();
    String normalized = (imageUrl == null || imageUrl.isBlank()) ? null : imageUrl.trim();
    if (normalized == null) {
      itemImages.remove(cleanId);
    } else {
      itemImages.put(cleanId, normalized);
    }
    itemDao.findById(cleanId).ifPresent(item -> {
      item.setImageUrl(normalized);
      itemDao.save(item);
    });
  }

  /** Lấy đường dẫn hoặc dữ liệu ảnh gắn với sản phẩm theo itemId (ưu tiên cache RAM, fallback DB). */
  public String getImageUrl(String itemId) {
    if (itemId == null || itemId.isBlank()) {
      return null;
    }
    String cleanId = itemId.trim();
    String cached = itemImages.get(cleanId);
    if (cached != null) {
      return cached;
    }
    Optional<Item> loaded = itemDao.findById(cleanId);
    if (loaded.isPresent() && loaded.get().getImageUrl() != null) {
      String fromDb = loaded.get().getImageUrl();
      itemImages.put(cleanId, fromDb);
      return fromDb;
    }
    return null;
  }

  /** Đặt lại ItemDao và bộ nhớ ảnh về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.itemDao = new InMemoryItemDao();
    this.itemImages.clear();
  }
}
