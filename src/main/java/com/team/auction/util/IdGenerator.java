package com.team.auction.util;

import java.util.UUID;

/**
 * Mục tiêu: Sinh mã định danh duy nhất cho Entity và Request.
 * Lý do: Đảm bảo ID không trùng lặp khi tạo User, Item, Auction và BidTransaction.
 * Triển khai: Sử dụng UUID.randomUUID() chuẩn của JDK.
 */
public final class IdGenerator {

  /** Ngăn khởi tạo trực tiếp lớp tiện ích sinh mã định danh. */
  private IdGenerator() {}

  /** Tạo chuỗi UUID ngẫu nhiên làm mã định danh duy nhất. */
  public static String nextId() {
    return UUID.randomUUID().toString();
  }
}
