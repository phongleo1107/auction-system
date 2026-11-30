package com.team.auction.bootstrap;

/**
 * Mục tiêu: Khởi tạo dữ liệu mẫu khi Server bắt đầu chạy với bộ nhớ trống.
 * Lý do: Giúp demo ngay được tài khoản admin, user, sản phẩm và phiên đấu giá In-Memory.
 * Triển khai: TODO kiểm tra UserManager.count() == 0 rồi nạp admin/admin123, alice, bob, 3 item và các phiên mẫu.
 */
public final class DataSeeder {

  /** Ngăn khởi tạo trực tiếp lớp tiện ích nạp dữ liệu mẫu. */
  private DataSeeder() {}

  /** Chạy quy trình nạp dữ liệu mẫu khi khởi động Server. */
  public static void run() {
    throw new UnsupportedOperationException("TODO: Nạp dữ liệu mẫu trong DataSeeder.run()");
  }
}
