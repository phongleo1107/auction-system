package com.team.auction.controller;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * Mục tiêu: Điều phối các yêu cầu quản lý sản phẩm và phiên đấu giá.
 * Lý do: Làm lớp adapter mỏng giữa RequestRouter và ItemManager/AuctionManager.
 * Triển khai: Xử lý CREATE_ITEM, MY_ITEMS, LIST_AUCTIONS, GET_AUCTION, CREATE_AUCTION, MY_AUCTIONS, CLOSE_MY_AUCTION.
 */
public class AuctionController {

  /** Tên action xác nhận thanh toán phiên thắng. */
  public static final String ACTION_PAY_AUCTION = "PAY_AUCTION";

  /** Tên action người thắng bỏ nhận hàng và chịu phí phạt 40%. */
  public static final String ACTION_FORFEIT_AUCTION = "FORFEIT_AUCTION";

  private final ItemManager itemManager;
  private final AuctionManager auctionManager;
  private final UserManager userManager;

  /** Khởi tạo AuctionController dùng các thể hiện Singleton mặc định. */
  public AuctionController() {
    this(ItemManager.getInstance(), AuctionManager.getInstance(), UserManager.getInstance());
  }

  /** Khởi tạo AuctionController với các Manager tùy chỉnh phục vụ kiểm thử. */
  public AuctionController(ItemManager itemManager, AuctionManager auctionManager,
      UserManager userManager) {
    this.itemManager = itemManager;
    this.auctionManager = auctionManager;
    this.userManager = userManager;
  }

  /** Mục tiêu: Tạo sản phẩm cho người bán đang hoạt động. Lý do: Chặn tài khoản bị khóa và hỗ trợ payload Client cũ. Triển khai: Kiểm tra User, ghép fallback brand/model vào attributes rồi gọi ItemManager. */
  public Response createItem(Request request, Session session) {
    String action = ActionType.CREATE_ITEM.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String sellerId = ControllerHelper.requireAuthenticatedUserId(session);
      requireActiveSeller(sellerId);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      ItemCategory category = ControllerHelper.getOptionalEnum(data, "category", ItemCategory.class);
      String name = ControllerHelper.getRequiredString(data, "name", "name");
      String description = ControllerHelper.getOptionalString(data, "description");
      BigDecimal startingPrice = ControllerHelper.getRequiredBigDecimal(
          data, "startingPrice", "startingPrice");
      ItemCondition condition = ControllerHelper.getOptionalEnum(
          data, "condition", ItemCondition.class);
      Map<String, Object> attributes = new HashMap<>(ControllerHelper.getOptionalMap(data, "attributes"));
      for (String key : List.of("brand", "model", "warrantyMonths", "artist", "yearCreated",
          "medium", "make", "year", "mileageKm")) {
        if (!attributes.containsKey(key) && data.containsKey(key)) {
          attributes.put(key, data.get(key));
        }
      }
      Item item = itemManager.createItem(category, name, description, sellerId,
          startingPrice, condition, attributes);
      String imageUrl = ControllerHelper.getOptionalString(data, "imageUrl");
      if (imageUrl == null) {
        imageUrl = ControllerHelper.getOptionalString(data, "imagePath");
      }
      if (imageUrl != null) {
        itemManager.setImageUrl(item.getId(), imageUrl);
      }
      return Response.success(action, "Tạo sản phẩm thành công",
          ControllerHelper.toItemMap(item, itemManager), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Mục tiêu: Cập nhật tên, mô tả và thuộc tính sản phẩm bởi chính người bán sở hữu sản phẩm. */
  public Response updateItem(Request request, Session session) {
    String action = ActionType.UPDATE_ITEM.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String sellerId = ControllerHelper.requireAuthenticatedUserId(session);
      requireActiveSeller(sellerId);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String itemId = ControllerHelper.getOptionalString(data, "itemId");
      if (itemId == null || itemId.isBlank()) {
        String auctionId = ControllerHelper.getOptionalString(data, "auctionId");
        if (auctionId != null && !auctionId.isBlank()) {
          Auction auction = auctionManager.findById(auctionId)
              .orElseThrow(() -> new AuctionException("Không tìm thấy phiên đấu giá: " + auctionId));
          itemId = auction.getItemId();
        }
      }
      if (itemId == null || itemId.isBlank()) {
        throw new AuctionException("Thiếu mã sản phẩm (itemId)");
      }
      String name = ControllerHelper.getRequiredString(data, "name", "name");
      String description = ControllerHelper.getOptionalString(data, "description");
      Map<String, Object> attributes = new HashMap<>(ControllerHelper.getOptionalMap(data, "attributes"));
      for (String key : List.of("brand", "model", "warrantyMonths", "artist", "yearCreated",
          "medium", "make", "year", "mileageKm", "size", "material", "origin", "rarity")) {
        if (!attributes.containsKey(key) && data.containsKey(key)) {
          attributes.put(key, data.get(key));
        }
      }
      Item updated = itemManager.updateItem(itemId, sellerId, name, description, attributes);
      return Response.success(action, "Cập nhật sản phẩm thành công",
          ControllerHelper.toItemMap(updated, itemManager), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu lấy danh sách sản phẩm của người dùng hiện tại. */
  public Response myItems(Request request, Session session) {
    String action = ActionType.MY_ITEMS.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String sellerId = ControllerHelper.requireAuthenticatedUserId(session);
      List<Map<String, Object>> items = itemManager.findBySellerId(sellerId).stream()
          .map(item -> ControllerHelper.toItemMap(item, itemManager))
          .toList();
      return Response.success(action, "Lấy danh sách sản phẩm thành công", items, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu liệt kê và lọc danh sách phiên đấu giá. */
  public Response listAuctions(Request request) {
    String action = ActionType.LIST_AUCTIONS.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      AuctionStatus status = ControllerHelper.getOptionalEnum(data, "status", AuctionStatus.class);
      ItemCategory category = ControllerHelper.getOptionalEnum(data, "category", ItemCategory.class);
      String keyword = ControllerHelper.getOptionalString(data, "keyword");
      List<Map<String, Object>> auctions = auctionManager.listAuctions(status, category, keyword)
          .stream()
          .map(a -> ControllerHelper.toAuctionMap(a, itemManager, userManager))
          .toList();
      return Response.success(action, "Lấy danh sách phiên đấu giá thành công", auctions, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu lấy thông tin chi tiết một phiên đấu giá. */
  public Response getAuction(Request request) {
    String action = ActionType.GET_AUCTION.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      Auction auction = auctionManager.findById(auctionId)
          .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên đấu giá: " + auctionId));
      return Response.success(action, "Lấy chi tiết phiên đấu giá thành công",
          ControllerHelper.toAuctionMap(auction, itemManager, userManager), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu tạo mới phiên đấu giá. */
  public Response createAuction(Request request, Session session) {
    String action = ActionType.CREATE_AUCTION.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String sellerId = ControllerHelper.requireAuthenticatedUserId(session);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String itemId = ControllerHelper.getRequiredString(data, "itemId", "itemId");
      BigDecimal minBidStep = ControllerHelper.getRequiredBigDecimal(
          data, "minBidStep", "minBidStep");
      LocalDateTime startTime = ControllerHelper.getOptionalDateTime(data, "startTime");
      LocalDateTime endTime = ControllerHelper.getOptionalDateTime(data, "endTime");
      if (startTime == null) {
        startTime = LocalDateTime.now();
      }
      if (endTime == null) {
        BigDecimal durationMinutes = ControllerHelper.getOptionalBigDecimal(data, "durationMinutes");
        if (durationMinutes == null || durationMinutes.compareTo(BigDecimal.ZERO) <= 0) {
          throw new IllegalArgumentException("Thiếu endTime hoặc durationMinutes hợp lệ");
        }
        endTime = startTime.plusMinutes(durationMinutes.longValue());
      }
      Auction auction = auctionManager.createAuction(itemId, sellerId, minBidStep, startTime, endTime);
      return Response.success(action, "Tạo phiên đấu giá thành công",
          ControllerHelper.toAuctionMap(auction, itemManager, userManager), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu lấy danh sách phiên đấu giá của người bán hiện tại. */
  public Response myAuctions(Request request, Session session) {
    String action = ActionType.MY_AUCTIONS.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String sellerId = ControllerHelper.requireAuthenticatedUserId(session);
      List<Map<String, Object>> auctions = auctionManager.getSellerAuctions(sellerId).stream()
          .map(a -> ControllerHelper.toAuctionMap(a, itemManager, userManager))
          .toList();
      return Response.success(action, "Lấy danh sách phiên của tôi thành công", auctions, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Mục tiêu: Đóng phiên của người bán đang hoạt động. Lý do: Tài khoản bị khóa không thể quản lý phiên. Triển khai: Kiểm tra trạng thái người bán trước khi gọi AuctionManager. */
  public Response closeMyAuction(Request request, Session session) {
    String action = ActionType.CLOSE_MY_AUCTION.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String sellerId = ControllerHelper.requireAuthenticatedUserId(session);
      requireActiveSeller(sellerId);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      auctionManager.closeAuction(auctionId, sellerId, false);
      Map<String, Object> result = auctionManager.findById(auctionId)
          .map(a -> ControllerHelper.toAuctionMap(a, itemManager, userManager))
          .orElse(Map.of("auctionId", auctionId));
      return Response.success(action, "Đóng phiên đấu giá thành công", result, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /**
   * Mục tiêu: Xử lý yêu cầu xác nhận thanh toán của người thắng phiên đấu giá.
   * Lý do: Chuyển phiên FINISHED sang PAID và ghi nhận doanh thu người bán đúng thời điểm.
   * Triển khai: Xác thực phiên người dùng, gọi AuctionManager.payAuction và trả Auction DTO kèm số dư mới nhất.
   */
  public Response payAuction(Request request, Session session) {
    String requestId = ControllerHelper.requestId(request);
    try {
      String winnerId = ControllerHelper.requireAuthenticatedUserId(session);
      requireActiveSeller(winnerId);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      Auction auction = auctionManager.payAuction(auctionId, winnerId);
      Map<String, Object> result = ControllerHelper.toAuctionMap(auction, itemManager, userManager);
      userManager.findById(winnerId).ifPresent(user -> result.put("balance", user.getBalance()));
      return Response.success(ACTION_PAY_AUCTION, "Thanh toán phiên đấu giá thành công",
          result, requestId);
    } catch (Exception e) {
      return Response.error(ACTION_PAY_AUCTION, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /**
   * Mục tiêu: Xử lý yêu cầu bỏ nhận hàng của người thắng phiên đấu giá kèm phí phạt 40% giá khởi điểm.
   * Lý do: Chuyển phiên FINISHED sang CANCELED, hoàn phần chênh lệch cho người thắng và bù phạt cho người bán.
   * Triển khai: Xác thực phiên người dùng, gọi AuctionManager.forfeitAuction và trả Auction DTO kèm penalty và balance.
   */
  public Response forfeitAuction(Request request, Session session) {
    String requestId = ControllerHelper.requestId(request);
    try {
      String winnerId = ControllerHelper.requireAuthenticatedUserId(session);
      requireActiveSeller(winnerId);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      BigDecimal penalty = auctionManager.forfeitAuction(auctionId, winnerId);
      Map<String, Object> result = auctionManager.findById(auctionId)
          .map(a -> ControllerHelper.toAuctionMap(a, itemManager, userManager))
          .orElseGet(() -> new HashMap<>(Map.of("auctionId", auctionId)));
      result.put("penalty", penalty);
      userManager.findById(winnerId).ifPresent(user -> result.put("balance", user.getBalance()));
      return Response.success(ACTION_FORFEIT_AUCTION,
          "Đã bỏ nhận hàng và áp dụng phí phạt 40% giá khởi điểm", result, requestId);
    } catch (Exception e) {
      return Response.error(ACTION_FORFEIT_AUCTION, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Mục tiêu: Xác nhận người bán được phép thao tác. Lý do: Tài khoản bị khóa không thể quản lý sản phẩm hoặc phiên. Triển khai: Tải User và từ chối trạng thái BANNED. */
  private void requireActiveSeller(String sellerId) {
    User seller = userManager.findById(sellerId)
        .orElseThrow(() -> new AuthenticationException("Không tìm thấy người dùng"));
    if (seller.getStatus() == UserStatus.BANNED) {
      throw new AuthenticationException("Tài khoản đã bị khóa");
    }
  }
}
