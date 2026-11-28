package com.team.auction.config;

/**
 * Mục tiêu: Quản lý tập trung các tham số cấu hình của Server và nghiệp vụ.
 * Lý do: Tránh hard-code số cổng hoặc thời gian gia hạn rải rác trong mã nguồn.
 * Triển khai: Cung cấp các hằng số mặc định và đọc từ biến môi trường nếu có.
 */
public final class AppConfig {

  public static final int SERVER_PORT = 8888;
  public static final int SERVER_MAX_THREADS = 32;
  public static final int SNIPING_THRESHOLD_SECONDS = 30;
  public static final int SNIPING_EXTENSION_SECONDS = 60;
  public static final long LIFECYCLE_TICK_SECONDS = 1;

  private AppConfig() {}

  /**
   * Mục tiêu: Lấy cổng TCP Server từ biến môi trường hoặc giá trị mặc định.
   * Lý do: Cho phép thay đổi cổng linh hoạt khi triển khai trên máy khác nhau.
   * Triển khai: Đọc biến môi trường SERVER_PORT và fallback về SERVER_PORT mặc định.
   */
  public static int getServerPort() {
    String env = System.getenv("SERVER_PORT");
    if (env != null && !env.isBlank()) {
      try {
        return Integer.parseInt(env.trim());
      } catch (NumberFormatException ignored) {
        return SERVER_PORT;
      }
    }
    return SERVER_PORT;
  }
}
