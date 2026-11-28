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

  public Response login(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý LOGIN và cập nhật Session");
  }

  public Response register(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý REGISTER");
  }

  public Response logout(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý LOGOUT và xóa Session");
  }

  public Response getProfile(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Trả về thông tin hồ sơ người dùng hiện tại");
  }

  public Response updatePassword(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý đổi mật khẩu");
  }

  public Response topUp(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý nạp tiền");
  }
}
