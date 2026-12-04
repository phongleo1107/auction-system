package com.team.auction.controller;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.exception.UserNotFoundException;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Mục tiêu: Điều phối các yêu cầu liên quan đến tài khoản người dùng từ Server.
 * Lý do: Tách lớp chuyển đổi JSON Request/Response khỏi logic của UserManager.
 * Triển khai: Gọi UserManager cho LOGIN, REGISTER, LOGOUT, GET_PROFILE, UPDATE_PASSWORD, TOP_UP và trả DTO an toàn.
 */
public class UserController {

  private final UserManager userManager;

  /** Khởi tạo UserController dùng thể hiện Singleton mặc định của UserManager. */
  public UserController() {
    this(UserManager.getInstance());
  }

  /** Khởi tạo UserController với UserManager tùy chỉnh phục vụ kiểm thử. */
  public UserController(UserManager userManager) {
    this.userManager = userManager;
  }

  /** Xử lý yêu cầu đăng nhập và gắn thông tin người dùng vào phiên kết nối. */
  public Response login(Request request, Session session) {
    String action = ActionType.LOGIN.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String username = ControllerHelper.getRequiredString(data, "username", "username");
      String password = ControllerHelper.getRequiredString(data, "password", "password");
      User user = userManager.login(username, password);
      if (session != null) {
        session.login(user.getId(), user.getUsername(), user.getRole());
      }
      return Response.success(action, "Đăng nhập thành công",
          ControllerHelper.toSafeUserMap(user), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Mục tiêu: Đăng ký tài khoản thường mới. Lý do: Payload công khai không được tự cấp quyền quản trị hoặc số dư lớn. Triển khai: Bỏ qua role, chỉ cho số dư khởi tạo tối đa 100.000 rồi tạo Role.NORMAL. */
  public Response register(Request request) {
    String action = ActionType.REGISTER.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String username = ControllerHelper.getRequiredString(data, "username", "username");
      String password = ControllerHelper.getRequiredString(data, "password", "password");
      String email = ControllerHelper.getRequiredString(data, "email", "email");
      String fullName = ControllerHelper.getOptionalString(data, "fullName");
      BigDecimal initialBalance = ControllerHelper.getOptionalBigDecimal(data, "balance");
      if (initialBalance != null && initialBalance.compareTo(BigDecimal.ZERO) < 0) {
        throw new IllegalArgumentException("Số dư ban đầu không được âm");
      }
      if (initialBalance != null && initialBalance.compareTo(new BigDecimal("100000")) > 0) {
        throw new IllegalArgumentException("Số dư ban đầu không được vượt quá 100000");
      }
      User user = userManager.register(username, password, email, fullName, Role.NORMAL);
      if (initialBalance != null && initialBalance.compareTo(BigDecimal.ZERO) > 0) {
        userManager.topUp(user.getId(), initialBalance);
      }
      return Response.success(action, "Đăng ký tài khoản thành công",
          ControllerHelper.toSafeUserMap(user), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu đăng xuất và xóa thông tin khỏi phiên kết nối. */
  public Response logout(Request request, Session session) {
    String action = ActionType.LOGOUT.name();
    String requestId = ControllerHelper.requestId(request);
    if (session != null) {
      session.logout();
    }
    return Response.success(action, "Đăng xuất thành công", null, requestId);
  }

  /** Xử lý yêu cầu lấy thông tin hồ sơ người dùng đang đăng nhập. */
  public Response getProfile(Request request, Session session) {
    String action = ActionType.GET_PROFILE.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String userId = ControllerHelper.requireAuthenticatedUserId(session);
      User user = userManager.findById(userId)
          .orElseThrow(() -> new UserNotFoundException("Không tìm thấy người dùng: " + userId));
      return Response.success(action, "Lấy thông tin hồ sơ thành công",
          ControllerHelper.toSafeUserMap(user), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu đổi mật khẩu tài khoản. */
  public Response updatePassword(Request request, Session session) {
    String action = ActionType.UPDATE_PASSWORD.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String userId = ControllerHelper.requireAuthenticatedUserId(session);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String oldPassword = ControllerHelper.getRequiredString(data, "oldPassword", "oldPassword");
      String newPassword = ControllerHelper.getRequiredString(data, "newPassword", "newPassword");
      userManager.changePassword(userId, oldPassword, newPassword);
      return Response.success(action, "Đổi mật khẩu thành công", null, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Mục tiêu: Nạp tiền qua API cho tài khoản đang hoạt động. Lý do: Chặn nạp tiền tài khoản bị khóa và giới hạn giao dịch công khai. Triển khai: Giới hạn mỗi lần nạp tối đa 100.000 rồi gọi UserManager. */
  public Response topUp(Request request, Session session) {
    String action = ActionType.TOP_UP.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String userId = ControllerHelper.requireAuthenticatedUserId(session);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      BigDecimal amount = ControllerHelper.getRequiredBigDecimal(data, "amount", "amount");
      if (amount.compareTo(new BigDecimal("100000")) > 0) {
        throw new IllegalArgumentException("Mỗi lần nạp không được vượt quá 100000");
      }
      userManager.topUp(userId, amount);
      User updated = userManager.findById(userId)
          .orElseThrow(() -> new UserNotFoundException("Không tìm thấy người dùng: " + userId));
      return Response.success(action, "Nạp tiền thành công",
          ControllerHelper.toSafeUserMap(updated), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }
}
