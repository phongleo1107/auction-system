package com.team.auction.client;

/**
 * Mục tiêu: Điểm vào phụ để khởi chạy JavaFX khi đóng gói dưới dạng fat JAR.
 * Lý do: Tránh lỗi kiểm tra module JavaFX của JVM khi chạy trực tiếp lớp Application.
 * Triển khai: Gọi ClientApp.main(args).
 */
public final class Launcher {

  /** Ngăn khởi tạo trực tiếp lớp tiện ích Launcher. */
  private Launcher() {}

  /** Điểm vào phụ chuyển tiếp tham số sang ClientApp.main. */
  public static void main(String[] args) {
    ClientApp.main(args);
  }
}
