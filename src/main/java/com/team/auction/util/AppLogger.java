package com.team.auction.util;

import java.util.logging.Logger;

/**
 * Mục tiêu: Cung cấp Logger thống nhất cho các thành phần trong hệ thống.
 * Lý do: Chuẩn hóa định dạng ghi log trên cả Server và Client.
 * Triển khai: Bọc java.util.logging.Logger theo tên class.
 */
public final class AppLogger {

  private AppLogger() {}

  /**
   * Mục tiêu: Lấy đối tượng Logger gắn với một class cụ thể.
   * Lý do: Dễ truy vết nguồn gốc log theo tên lớp.
   * Triển khai: Gọi Logger.getLogger với tên đầy đủ của class.
   */
  public static Logger get(Class<?> clazz) {
    return Logger.getLogger(clazz.getName());
  }
}
