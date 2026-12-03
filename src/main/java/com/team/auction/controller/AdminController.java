package com.team.auction.controller;

import com.team.auction.model.entity.User;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mục tiêu: Điều phối các yêu cầu quản trị hệ thống dành riêng cho Admin.
 * Lý do: Tách biệt API quản trị khỏi luồng người dùng thường.
 * Triển khai: Xử lý LIST_USERS, BAN_USER, UNBAN_USER và ADMIN_CLOSE_AUCTION.
 */
public class AdminController {

  private final UserManager userManager;
  private final AuctionManager auctionManager;
  private final ItemManager itemManager;

  /** Khởi tạo AdminController dùng các thể hiện Singleton mặc định. */
  public AdminController() {
    this(UserManager.getInstance(), AuctionManager.getInstance(), ItemManager.getInstance());
  }

  /** Khởi tạo AdminController với các Manager tùy chỉnh phục vụ kiểm thử. */
  public AdminController(UserManager userManager, AuctionManager auctionManager,
      ItemManager itemManager) {
    this.userManager = userManager;
    this.auctionManager = auctionManager;
    this.itemManager = itemManager;
  }

  /** Xử lý yêu cầu lấy danh sách toàn bộ người dùng cho quản trị viên. */
  public Response listUsers(Request request) {
    String action = ActionType.LIST_USERS.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String keyword = ControllerHelper.getOptionalString(data, "keyword");
      String lowerKeyword = keyword != null ? keyword.toLowerCase(Locale.ROOT) : null;
      List<Map<String, Object>> users = userManager.findAll().stream()
          .filter(u -> matchesKeyword(u, lowerKeyword))
          .map(ControllerHelper::toSafeUserMap)
          .toList();
      return Response.success(action, "Lấy danh sách người dùng thành công", users, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu khóa tài khoản người dùng. */
  public Response banUser(Request request) {
    String action = ActionType.BAN_USER.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String userId = ControllerHelper.getRequiredString(data, "userId", "userId");
      userManager.setBanned(userId, true);
      Map<String, Object> result = userManager.findById(userId)
          .map(ControllerHelper::toSafeUserMap)
          .orElse(Map.of("userId", userId));
      return Response.success(action, "Khóa tài khoản thành công", result, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu mở khóa tài khoản người dùng. */
  public Response unbanUser(Request request) {
    String action = ActionType.UNBAN_USER.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String userId = ControllerHelper.getRequiredString(data, "userId", "userId");
      userManager.setBanned(userId, false);
      Map<String, Object> result = userManager.findById(userId)
          .map(ControllerHelper::toSafeUserMap)
          .orElse(Map.of("userId", userId));
      return Response.success(action, "Mở khóa tài khoản thành công", result, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu đóng phiên đấu giá với quyền quản trị viên. */
  public Response closeAuction(Request request) {
    String action = ActionType.ADMIN_CLOSE_AUCTION.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      auctionManager.closeAuction(auctionId, "ADMIN", true);
      Map<String, Object> result = auctionManager.findById(auctionId)
          .map(a -> ControllerHelper.toAuctionMap(a, itemManager, userManager))
          .orElse(Map.of("auctionId", auctionId));
      return Response.success(action, "Đóng phiên đấu giá bởi Admin thành công", result, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Kiểm tra người dùng có khớp từ khóa tìm kiếm theo username, họ tên hoặc email hay không. */
  private boolean matchesKeyword(User user, String lowerKeyword) {
    if (lowerKeyword == null) {
      return true;
    }
    return containsIgnoreCase(user.getUsername(), lowerKeyword)
        || containsIgnoreCase(user.getFullName(), lowerKeyword)
        || containsIgnoreCase(user.getEmail(), lowerKeyword);
  }

  /** Kiểm tra chuỗi có chứa từ khóa viết thường hay không. */
  private boolean containsIgnoreCase(String value, String lowerKeyword) {
    return value != null && value.toLowerCase(Locale.ROOT).contains(lowerKeyword);
  }
}
