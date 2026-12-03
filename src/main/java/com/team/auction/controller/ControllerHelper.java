package com.team.auction.controller;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.protocol.Request;
import com.team.auction.server.Session;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mục tiêu: Cung cấp các hàm tiện ích parse dữ liệu Request và ánh xạ DTO an toàn cho tầng Controller.
 * Lý do: Tránh lặp code kiểm tra tham số JSON và đảm bảo không bao giờ rò rỉ passwordHash/passwordSalt.
 * Triển khai: Lớp tiện ích package-private dùng chung cho UserController, AuctionController, BidController, AdminController.
 */
final class ControllerHelper {

  /** Ngăn khởi tạo trực tiếp lớp tiện ích tĩnh. */
  private ControllerHelper() {}

  /** Lấy requestId an toàn từ Request kể cả khi Request là null. */
  static String requestId(Request request) {
    return request != null ? request.getRequestId() : null;
  }

  /** Lấy bản đồ data an toàn từ Request, trả về map rỗng nếu thiếu. */
  static Map<String, Object> dataOf(Request request) {
    if (request == null || request.getData() == null) {
      return Collections.emptyMap();
    }
    return request.getData();
  }

  /** Kiểm tra phiên kết nối đã đăng nhập và trả về userId. */
  static String requireAuthenticatedUserId(Session session) {
    if (session == null || !session.isAuthenticated() || session.getUserId() == null) {
      throw new IllegalStateException("Chưa đăng nhập");
    }
    return session.getUserId();
  }

  /** Đọc chuỗi tùy chọn từ payload và cắt khoảng trắng hai đầu. */
  static String getOptionalString(Map<String, Object> data, String key) {
    if (data == null || !data.containsKey(key)) {
      return null;
    }
    Object raw = data.get(key);
    if (raw == null) {
      return null;
    }
    String text = raw.toString().trim();
    return text.isEmpty() ? null : text;
  }

  /** Đọc chuỗi bắt buộc từ payload và ném lỗi nếu rỗng hoặc thiếu. */
  static String getRequiredString(Map<String, Object> data, String key, String fieldLabel) {
    String value = getOptionalString(data, key);
    if (value == null) {
      throw new IllegalArgumentException("Thiếu tham số bắt buộc: " + fieldLabel);
    }
    return value;
  }

  /** Đọc số thực chính xác BigDecimal tùy chọn từ payload. */
  static BigDecimal getOptionalBigDecimal(Map<String, Object> data, String key) {
    if (data == null || !data.containsKey(key) || data.get(key) == null) {
      return null;
    }
    Object raw = data.get(key);
    if (raw instanceof BigDecimal bd) {
      return bd;
    }
    if (raw instanceof Number num) {
      if (raw instanceof Double || raw instanceof Float) {
        return BigDecimal.valueOf(num.doubleValue());
      }
      return new BigDecimal(num.toString());
    }
    String text = raw.toString().trim();
    if (text.isEmpty()) {
      return null;
    }
    try {
      return new BigDecimal(text);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("Giá trị số không hợp lệ cho trường " + key + ": " + text);
    }
  }

  /** Đọc số BigDecimal bắt buộc từ payload. */
  static BigDecimal getRequiredBigDecimal(Map<String, Object> data, String key, String fieldLabel) {
    BigDecimal value = getOptionalBigDecimal(data, key);
    if (value == null) {
      throw new IllegalArgumentException("Thiếu tham số bắt buộc: " + fieldLabel);
    }
    return value;
  }

  /** Đọc thời điểm LocalDateTime tùy chọn theo chuẩn ISO-8601 từ payload. */
  static LocalDateTime getOptionalDateTime(Map<String, Object> data, String key) {
    if (data == null || !data.containsKey(key) || data.get(key) == null) {
      return null;
    }
    Object raw = data.get(key);
    if (raw instanceof LocalDateTime dt) {
      return dt;
    }
    String text = raw.toString().trim();
    if (text.isEmpty()) {
      return null;
    }
    try {
      return LocalDateTime.parse(text);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("Định dạng thời gian không hợp lệ cho trường " + key + ": " + text);
    }
  }

  /** Đọc giá trị Enum tùy chọn không phân biệt hoa thường từ payload. */
  static <E extends Enum<E>> E getOptionalEnum(Map<String, Object> data, String key, Class<E> enumType) {
    String text = getOptionalString(data, key);
    if (text == null) {
      return null;
    }
    try {
      return Enum.valueOf(enumType, text.toUpperCase());
    } catch (IllegalArgumentException e) {
      throw new IllegalArgumentException("Giá trị không hợp lệ cho trường " + key + ": " + text);
    }
  }

  /** Đọc map thuộc tính con từ payload, trả về map rỗng nếu thiếu. */
  static Map<String, Object> getOptionalMap(Map<String, Object> data, String key) {
    if (data == null || !data.containsKey(key) || data.get(key) == null) {
      return Collections.emptyMap();
    }
    Object raw = data.get(key);
    if (!(raw instanceof Map<?, ?> rawMap)) {
      throw new IllegalArgumentException("Trường " + key + " phải là đối tượng JSON");
    }
    Map<String, Object> result = new LinkedHashMap<>();
    for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
      if (entry.getKey() != null) {
        result.put(entry.getKey().toString(), entry.getValue());
      }
    }
    return result;
  }

  /** Chuyển đổi User thành bản đồ JSON an toàn không chứa passwordHash hay passwordSalt. */
  static Map<String, Object> toSafeUserMap(User user) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", user.getId());
    map.put("userId", user.getId());
    map.put("username", user.getUsername());
    map.put("fullName", user.getFullName());
    map.put("email", user.getEmail());
    map.put("role", user.getRole() != null ? user.getRole().name() : null);
    map.put("status", user.getStatus() != null ? user.getStatus().name() : null);
    map.put("balance", user.getBalance());
    map.put("revenue", user.getRevenue());
    return map;
  }

  /** Chuyển đổi Auction kèm thông tin Item và username người bán/người thắng thành bản đồ JSON. */
  static Map<String, Object> toAuctionMap(Auction auction, ItemManager itemManager, UserManager userManager) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", auction.getId());
    map.put("auctionId", auction.getId());
    map.put("itemId", auction.getItemId());
    map.put("sellerId", auction.getSellerId());
    map.put("sellerName", resolveUsername(userManager, auction.getSellerId()));
    map.put("startTime", auction.getStartTime());
    map.put("endTime", auction.getEndTime());
    map.put("minBidStep", auction.getMinBidStep());
    map.put("currentPrice", auction.getCurrentPrice());
    map.put("currentWinnerId", auction.getCurrentWinnerId());
    map.put("winnerName", resolveUsername(userManager, auction.getCurrentWinnerId()));
    map.put("status", auction.getStatus() != null ? auction.getStatus().name() : null);
    map.put("totalBids", auction.getTotalBids());
    map.put("remainingSeconds", auction.getRemainingSeconds());
    map.put("minNextBid", auction.minNextBid());
    if (itemManager != null && auction.getItemId() != null) {
      itemManager.findById(auction.getItemId()).ifPresent(item -> {
        map.put("itemName", item.getName());
        map.put("itemDescription", item.getDescription());
        map.put("category", item.getCategory() != null ? item.getCategory().name() : null);
        map.put("condition", item.getCondition() != null ? item.getCondition().name() : null);
        map.put("startingPrice", item.getStartingPrice());
      });
    }
    return map;
  }

  /** Chuyển đổi Item thành bản đồ JSON chuẩn hóa. */
  static Map<String, Object> toItemMap(Item item) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", item.getId());
    map.put("itemId", item.getId());
    map.put("name", item.getName());
    map.put("description", item.getDescription());
    map.put("sellerId", item.getSellerId());
    map.put("startingPrice", item.getStartingPrice());
    map.put("category", item.getCategory() != null ? item.getCategory().name() : null);
    map.put("condition", item.getCondition() != null ? item.getCondition().name() : null);
    return map;
  }

  /** Chuyển đổi BidTransaction kèm tên người đặt giá thành bản đồ JSON. */
  static Map<String, Object> toBidMap(BidTransaction bid, UserManager userManager) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", bid.getId());
    map.put("bidId", bid.getId());
    map.put("auctionId", bid.getAuctionId());
    map.put("bidderId", bid.getBidderId());
    map.put("bidderName", resolveUsername(userManager, bid.getBidderId()));
    map.put("amount", bid.getAmount());
    map.put("bidTime", bid.getBidTime());
    map.put("status", bid.getStatus() != null ? bid.getStatus().name() : null);
    return map;
  }

  /** Chuyển đổi AutoBid thành bản đồ JSON. */
  static Map<String, Object> toAutoBidMap(AutoBid autoBid) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("id", autoBid.getId());
    map.put("auctionId", autoBid.getAuctionId());
    map.put("bidderId", autoBid.getBidderId());
    map.put("maxAmount", autoBid.getMaxAmount());
    map.put("active", autoBid.isActive());
    return map;
  }

  /** Tra cứu username theo userId nếu có, trả về userId nếu không tìm thấy. */
  static String resolveUsername(UserManager userManager, String userId) {
    if (userId == null) {
      return null;
    }
    if (userManager == null) {
      return userId;
    }
    return userManager.findById(userId).map(User::getUsername).orElse(userId);
  }

  /** Rút trích thông báo lỗi an toàn từ ngoại lệ. */
  static String errorMessage(Exception e) {
    return (e != null && e.getMessage() != null && !e.getMessage().isBlank())
        ? e.getMessage()
        : "Lỗi xử lý yêu cầu";
  }
}
