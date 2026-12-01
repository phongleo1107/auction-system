package com.team.auction.model.enums;

/**
 * Mục tiêu: Định nghĩa vai trò người dùng trong hệ thống.
 * Lý do: Phân quyền thao tác quản trị (ADMIN) với người dùng thường (NORMAL vừa mua vừa bán).
 * Triển khai: Khai báo hai vai trò NORMAL và ADMIN.
 */
public enum Role {
  NORMAL,
  ADMIN
}
