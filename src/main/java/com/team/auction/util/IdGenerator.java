package com.team.auction.util;

import java.util.UUID;

/**
 * Mục tiêu: Sinh mã định danh duy nhất cho Entity và Request.
 * Lý do: Đảm bảo ID không trùng lặp khi tạo User, Item, Auction và BidTransaction.
 * Triển khai: Sử dụng UUID.randomUUID() chuẩn của JDK.
 */
public final class IdGenerator {

  private IdGenerator() {}

  /**
   * Mục tiêu: Tạo một chuỗi UUID ngẫu nhiên.
   * Lý do: Cung cấp khóa chính duy nhất cho đối tượng mới.
   * Triển khai: Trả về UUID.randomUUID().toString().
   */
  public static String nextId() {
    return UUID.randomUUID().toString();
  }
}
