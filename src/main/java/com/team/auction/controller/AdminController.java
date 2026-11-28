package com.team.auction.controller;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;

/**
 * Mục tiêu: Điều phối các yêu cầu quản trị hệ thống dành riêng cho Admin.
 * Lý do: Tách biệt API quản trị khỏi luồng người dùng thường.
 * Triển khai: TODO xử lý LIST_USERS, BAN_USER, UNBAN_USER và ADMIN_CLOSE_AUCTION.
 */
public class AdminController {

  public Response listUsers(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý LIST_USERS");
  }

  public Response banUser(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý BAN_USER");
  }

  public Response unbanUser(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý UNBAN_USER");
  }

  public Response closeAuction(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý ADMIN_CLOSE_AUCTION");
  }
}
