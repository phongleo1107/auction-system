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

  /** Lưu thông tin người dùng sau khi đăng nhập thành công. */
  public synchronized void login(String userId, String username, Role role) {
    this.userId = userId;
    this.username = username;
    this.role = role;
  }

  /** Xóa thông tin xác thực khỏi phiên hiện tại. */
  public synchronized void logout() {
    this.userId = null;
    this.username = null;
    this.role = null;
  }

  /** Kiểm tra phiên hiện tại đã đăng nhập hay chưa. */
  public synchronized boolean isAuthenticated() {
    return userId != null;
  }

  /** Kiểm tra người dùng trong phiên có vai trò quản trị viên hay không. */
  public synchronized boolean isAdmin() {
    return role == Role.ADMIN;
  }

  /** Lấy mã định danh người dùng của phiên hiện tại. */
  public synchronized String getUserId() {
    return userId;
  }

  /** Lấy tên đăng nhập của phiên hiện tại. */
  public synchronized String getUsername() {
    return username;
  }

  /** Lấy vai trò của người dùng trong phiên hiện tại. */
  public synchronized Role getRole() {
    return role;
  }
}
