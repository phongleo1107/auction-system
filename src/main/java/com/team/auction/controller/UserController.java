package com.team.auction.controller;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;

/**
 * Mục tiêu: Điều phối các yêu cầu liên quan đến tài khoản người dùng từ Server.
 * Lý do: Tách lớp chuyển đổi JSON Request/Response khỏi logic của UserManager.
 * Triển khai: TODO gọi UserManager cho LOGIN, REGISTER, LOGOUT, GET_PROFILE, UPDATE_PASSWORD, TOP_UP.
 */
public class UserController {

  /** Xử lý yêu cầu đăng nhập và gắn thông tin người dùng vào phiên kết nối. */
  public Response login(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý LOGIN và cập nhật Session");
  }

  /** Xử lý yêu cầu đăng ký tài khoản người dùng mới. */
  public Response register(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý REGISTER");
  }

  /** Xử lý yêu cầu đăng xuất và xóa thông tin khỏi phiên kết nối. */
  public Response logout(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý LOGOUT và xóa Session");
  }

  /** Xử lý yêu cầu lấy thông tin hồ sơ người dùng đang đăng nhập. */
  public Response getProfile(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Trả về thông tin hồ sơ người dùng hiện tại");
  }

  /** Xử lý yêu cầu đổi mật khẩu tài khoản. */
  public Response updatePassword(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý đổi mật khẩu");
  }

  /** Xử lý yêu cầu nạp thêm tiền vào số dư tài khoản. */
  public Response topUp(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý nạp tiền");
  }
}
