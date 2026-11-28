package com.team.auction.server;

import com.team.auction.model.enums.Role;

/**
 * Mục tiêu: Lưu trữ trạng thái xác thực của một kết nối Socket phía Server.
 * Lý do: Xác định danh tính và vai trò người dùng mà không phụ thuộc payload client gửi lên.
 * Triển khai: Lưu userId, username và role với các phương thức login/logout/isAuthenticated.
 */
public class Session {

  private String userId;
  private String username;
  private Role role;

  public synchronized void login(String userId, String username, Role role) {
    this.userId = userId;
    this.username = username;
    this.role = role;
  }

  public synchronized void logout() {
    this.userId = null;
    this.username = null;
    this.role = null;
  }

  public synchronized boolean isAuthenticated() {
    return userId != null;
  }

  public synchronized boolean isAdmin() {
    return role == Role.ADMIN;
  }

  public synchronized String getUserId() {
    return userId;
  }

  public synchronized String getUsername() {
    return username;
  }

  public synchronized Role getRole() {
    return role;
  }
}
