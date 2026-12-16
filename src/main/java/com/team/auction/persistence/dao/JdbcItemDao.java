package com.team.auction.persistence.dao;

import com.google.gson.reflect.TypeToken;
import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Collectible;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Fashion;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.persistence.db.DatabaseConnection;
import com.team.auction.util.JsonHelper;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Mục tiêu: Cài đặt lưu trữ và truy vấn sản phẩm đấu giá trên MySQL thông qua JDBC thuần.
 * Lý do: Lưu bền vững cả thuộc tính chung lẫn thuộc tính đặc thù theo danh mục của Item.
 * Triển khai: Tuần tự hóa thuộc tính riêng thành JSON vào cột attributes_json và khôi phục qua ItemFactory.
 */
public class JdbcItemDao implements ItemDao {

  private static final Type ATTRIBUTES_MAP_TYPE =
      new TypeToken<Map<String, Object>>() {}.getType();

  private static final String SELECT_COLUMNS =
      "id, seller_id, name, description, starting_price, category, item_condition, "
          + "image_url, attributes_json, created_at";

  private static final String UPSERT_SQL =
      "INSERT INTO items (id, seller_id, name, description, starting_price, category, "
          + "item_condition, image_url, attributes_json, created_at) "
          + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
          + "ON DUPLICATE KEY UPDATE "
          + "name = VALUES(name), "
          + "description = VALUES(description), "
          + "starting_price = VALUES(starting_price), "
          + "category = VALUES(category), "
          + "item_condition = VALUES(item_condition), "
          + "image_url = VALUES(image_url), "
          + "attributes_json = VALUES(attributes_json)";

  private final DatabaseConnection db;

  /** Khởi tạo JdbcItemDao sử dụng DatabaseConnection mặc định. */
  public JdbcItemDao() {
    this(DatabaseConnection.getDefault());
  }

  /** Khởi tạo JdbcItemDao với DatabaseConnection chỉ định (phục vụ kiểm thử). */
  public JdbcItemDao(DatabaseConnection db) {
    this.db = Objects.requireNonNull(db, "DatabaseConnection không được null");
  }

  /** Lưu mới hoặc cập nhật thông tin sản phẩm xuống bảng items. */
  @Override
  public void save(Item item) {
    Objects.requireNonNull(item, "item không được null");
    Objects.requireNonNull(item.getId(), "item.id không được null");

    LocalDateTime createdAt = item.getCreatedAt() != null ? item.getCreatedAt() : LocalDateTime.now();
    String attributesJson = JsonHelper.toJson(extractAttributes(item));

    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(UPSERT_SQL)) {
        ps.setString(1, item.getId());
        ps.setString(2, item.getSellerId());
        ps.setString(3, item.getName());
        ps.setString(4, item.getDescription() != null ? item.getDescription() : "");
        ps.setBigDecimal(5, item.getStartingPrice());
        ps.setString(6, (item.getCategory() != null ? item.getCategory() : ItemCategory.OTHER).name());
        ps.setString(7, (item.getCondition() != null ? item.getCondition() : ItemCondition.USED).name());
        ps.setString(8, item.getImageUrl());
        ps.setString(9, attributesJson);
        ps.setTimestamp(10, Timestamp.valueOf(createdAt));
        ps.executeUpdate();
      }
    });
  }

  /** Tìm sản phẩm theo mã định danh. */
  @Override
  public Optional<Item> findById(String id) {
    if (id == null || id.isBlank()) {
      return Optional.empty();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM items WHERE id = ?";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, id.trim());
        try (ResultSet rs = ps.executeQuery()) {
          return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
      }
    });
  }

  /** Lấy danh sách sản phẩm thuộc về một người bán. */
  @Override
  public List<Item> findBySellerId(String sellerId) {
    if (sellerId == null || sellerId.isBlank()) {
      return List.of();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM items WHERE seller_id = ? ORDER BY created_at DESC";
    return db.withConnection(conn -> {
      List<Item> items = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, sellerId.trim());
        try (ResultSet rs = ps.executeQuery()) {
          while (rs.next()) {
            items.add(mapRow(rs));
          }
        }
      }
      return List.copyOf(items);
    });
  }

  /** Lấy toàn bộ danh sách sản phẩm hiện có. */
  @Override
  public List<Item> findAll() {
    String sql = "SELECT " + SELECT_COLUMNS + " FROM items ORDER BY created_at DESC";
    return db.withConnection(conn -> {
      List<Item> items = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql);
          ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          items.add(mapRow(rs));
        }
      }
      return List.copyOf(items);
    });
  }

  /** Đếm tổng số sản phẩm trong bảng items. */
  @Override
  public int count() {
    String sql = "SELECT COUNT(*) FROM items";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql);
          ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getInt(1) : 0;
      }
    });
  }

  /** Trích xuất bản đồ thuộc tính riêng theo từng lớp con của Item để lưu JSON. */
  private static Map<String, Object> extractAttributes(Item item) {
    Map<String, Object> attrs = new LinkedHashMap<>();
    if (item instanceof Electronics e) {
      attrs.put(ItemFactory.ATTR_BRAND, e.getBrand());
      attrs.put(ItemFactory.ATTR_MODEL, e.getModel());
      attrs.put(ItemFactory.ATTR_WARRANTY_MONTHS, e.getWarrantyMonths());
    } else if (item instanceof Art a) {
      attrs.put(ItemFactory.ATTR_ARTIST, a.getArtist());
      attrs.put(ItemFactory.ATTR_YEAR_CREATED, a.getYearCreated());
      attrs.put(ItemFactory.ATTR_MEDIUM, a.getMedium());
    } else if (item instanceof Vehicle v) {
      attrs.put(ItemFactory.ATTR_MAKE, v.getMake());
      attrs.put(ItemFactory.ATTR_MODEL, v.getModel());
      attrs.put(ItemFactory.ATTR_YEAR, v.getYear());
      attrs.put(ItemFactory.ATTR_MILEAGE_KM, v.getMileageKm());
    } else if (item instanceof Fashion f) {
      attrs.put(ItemFactory.ATTR_BRAND, f.getBrand());
      attrs.put(ItemFactory.ATTR_SIZE, f.getSize());
      attrs.put(ItemFactory.ATTR_MATERIAL, f.getMaterial());
    } else if (item instanceof Collectible c) {
      attrs.put(ItemFactory.ATTR_ORIGIN, c.getOrigin());
      attrs.put(ItemFactory.ATTR_YEAR, c.getYear());
      attrs.put(ItemFactory.ATTR_RARITY, c.getRarity());
    }
    return attrs;
  }

  /** Ánh xạ một dòng ResultSet sang đúng lớp con của Item qua ItemFactory. */
  private static Item mapRow(ResultSet rs) throws SQLException {
    ItemCategory category = parseCategory(rs.getString("category"));
    ItemCondition condition = parseCondition(rs.getString("item_condition"));
    String attrsJson = rs.getString("attributes_json");
    Map<String, Object> attrs = parseAttributes(attrsJson);

    BigDecimal startingPrice = rs.getBigDecimal("starting_price");
    Item item = ItemFactory.createItem(
        category,
        rs.getString("name"),
        rs.getString("description"),
        rs.getString("seller_id"),
        startingPrice,
        condition,
        attrs,
        rs.getString("image_url"));
    item.setId(rs.getString("id"));
    Timestamp createdAt = rs.getTimestamp("created_at");
    if (createdAt != null) {
      item.setCreatedAt(createdAt.toLocalDateTime());
    }
    return item;
  }

  private static Map<String, Object> parseAttributes(String json) {
    if (json == null || json.isBlank()) {
      return Collections.emptyMap();
    }
    Map<String, Object> parsed = JsonHelper.gson().fromJson(json, ATTRIBUTES_MAP_TYPE);
    return parsed != null ? parsed : Collections.emptyMap();
  }

  private static ItemCategory parseCategory(String value) {
    if (value == null || value.isBlank()) {
      return ItemCategory.OTHER;
    }
    try {
      return ItemCategory.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return ItemCategory.OTHER;
    }
  }

  private static ItemCondition parseCondition(String value) {
    if (value == null || value.isBlank()) {
      return ItemCondition.USED;
    }
    try {
      return ItemCondition.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return ItemCondition.USED;
    }
  }
}
