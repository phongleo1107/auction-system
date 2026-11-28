package com.team.auction.server.command;

/**
 * Mục tiêu: Khai báo cấp độ quyền tối thiểu để thực thi một ActionType.
 * Lý do: Giúp RequestRouter chặn request chưa đăng nhập hoặc không phải Admin trước khi vào Controller.
 * Triển khai: Định nghĩa PUBLIC, USER và ADMIN.
 */
public enum AuthLevel {
  PUBLIC,
  USER,
  ADMIN
}
