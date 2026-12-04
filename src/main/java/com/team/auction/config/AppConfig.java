package com.team.auction.config;

/**
 * Mục tiêu: Quản lý tập trung các tham số cấu hình của Server và nghiệp vụ.
 * Lý do: Tránh hard-code số cổng hoặc thời gian gia hạn rải rác trong mã nguồn.
 * Triển khai: Cung cấp các hằng số mặc định và đọc từ biến môi trường nếu có.
 */
public final class AppConfig {

  /** Cổng TCP mặc định mà Server lắng nghe kết nối từ Client. */
  public static final int SERVER_PORT = 8888;
  /** Số luồng tối đa trong thread pool xử lý đồng thời các Client. */
  public static final int SERVER_MAX_THREADS = 32;
  /** Ngưỡng thời gian cuối phiên (giây) kích hoạt cơ chế Anti-Sniping. */
  public static final int SNIPING_THRESHOLD_SECONDS = 30;
  /** Số giây gia hạn thêm cho phiên đấu giá khi có bid trong vùng Anti-Sniping. */
  public static final int SNIPING_EXTENSION_SECONDS = 60;
  /** Chu kỳ quét vòng đời phiên đấu giá (giây) của bộ lập lịch trên Server. */
  public static final long LIFECYCLE_TICK_SECONDS = 1;

  /** Ngăn khởi tạo trực tiếp lớp cấu hình tĩnh. */
  private AppConfig() {}

  /** Lấy cổng TCP Server từ biến môi trường hoặc dùng giá trị mặc định. */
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
