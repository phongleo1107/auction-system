package com.team.auction.bootstrap;

/**
 * Mục tiêu: Khởi tạo dữ liệu mẫu khi Server bắt đầu chạy với bộ nhớ trống.
 * Lý do: Giúp demo ngay được tài khoản admin, user, sản phẩm và phiên đấu giá In-Memory.
 * Triển khai: TODO kiểm tra UserManager.count() == 0 rồi nạp admin/admin123, alice, bob, 3 item và các phiên mẫu.
 */
public final class DataSeeder {

  private DataSeeder() {}

  /**
   * Mục tiêu: Chạy quy trình nạp dữ liệu mẫu một lần lúc khởi động Server.
   * Lý do: Đảm bảo idempotent và sẵn sàng dữ liệu trước khi nhận kết nối Client.
   * Triển khai: TODO gọi UserManager, ItemManager và AuctionManager để tạo dữ liệu mẫu.
   */
  public static void run() {
    throw new UnsupportedOperationException("TODO: Nạp dữ liệu mẫu trong DataSeeder.run()");
  }
}
