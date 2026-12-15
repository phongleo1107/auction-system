package com.team.auction.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Mục tiêu: Quản lý tập trung các tham số cấu hình của Server, cơ sở dữ liệu và nghiệp vụ.
 * Lý do: Tránh hard-code số cổng, thông tin MySQL hoặc thời gian gia hạn rải rác trong mã nguồn.
 * Triển khai: Cung cấp các hằng số mặc định và đọc từ system property, biến môi trường hoặc tệp .env.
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

  /** Địa chỉ JDBC MySQL mặc định dùng cho môi trường phát triển cục bộ. */
  public static final String DEFAULT_DB_URL =
      "jdbc:mysql://localhost:3306/auction_db?useSSL=false&allowPublicKeyRetrieval=true"
          + "&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8";
  /** Tài khoản MySQL mặc định. */
  public static final String DEFAULT_DB_USER = "auction_user";
  /** Mật khẩu MySQL mặc định. */
  public static final String DEFAULT_DB_PASSWORD = "auction_pass";
  /** Chế độ lưu trữ mặc định khi khởi chạy Server (mysql hoặc memory). */
  public static final String DEFAULT_STORAGE_MODE = "mysql";

  private static volatile Map<String, String> cachedDotEnv;

  /** Ngăn khởi tạo trực tiếp lớp cấu hình tĩnh. */
  private AppConfig() {}

  /** Lấy cổng TCP Server từ biến môi trường / .env hoặc dùng giá trị mặc định. */
  public static int getServerPort() {
    String env = getSetting("SERVER_PORT", null);
    if (env != null && !env.isBlank()) {
      try {
        return Integer.parseInt(env.trim());
      } catch (NumberFormatException ignored) {
        return SERVER_PORT;
      }
    }
    return SERVER_PORT;
  }

  /** Lấy chuỗi kết nối JDBC MySQL từ cấu hình DB_URL hoặc ghép từ DB_HOST/DB_PORT/DB_NAME. */
  public static String getDbUrl() {
    String explicitUrl = getSetting("DB_URL", null);
    if (explicitUrl != null && !explicitUrl.isBlank()) {
      return explicitUrl.trim();
    }
    String host = getSetting("DB_HOST", null);
    String port = getSetting("DB_PORT", null);
    String dbName = getSetting("DB_NAME", null);
    if (host != null || port != null || dbName != null) {
      String resolvedHost = (host == null || host.isBlank()) ? "localhost" : host.trim();
      String resolvedPort = (port == null || port.isBlank()) ? "3306" : port.trim();
      String resolvedName = (dbName == null || dbName.isBlank()) ? "auction_db" : dbName.trim();
      return "jdbc:mysql://" + resolvedHost + ":" + resolvedPort + "/" + resolvedName
          + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh"
          + "&characterEncoding=UTF-8";
    }
    return DEFAULT_DB_URL;
  }

  /** Lấy tên tài khoản kết nối MySQL từ cấu hình hoặc giá trị mặc định. */
  public static String getDbUser() {
    return getSetting("DB_USER", DEFAULT_DB_USER);
  }

  /** Lấy mật khẩu kết nối MySQL từ cấu hình hoặc giá trị mặc định. */
  public static String getDbPassword() {
    return getSetting("DB_PASSWORD", DEFAULT_DB_PASSWORD);
  }

  /** Lấy chế độ lưu trữ của Server (mysql hoặc memory). */
  public static String getStorageMode() {
    return getSetting("STORAGE_MODE", DEFAULT_STORAGE_MODE);
  }

  /** Đọc cấu hình theo thứ tự ưu tiên: System property -> Biến môi trường -> Tệp .env -> Mặc định. */
  public static String getSetting(String key, String defaultValue) {
    if (key == null || key.isBlank()) {
      return defaultValue;
    }
    String prop = System.getProperty(key);
    if (prop != null && !prop.isBlank()) {
      return prop.trim();
    }
    String env = System.getenv(key);
    if (env != null && !env.isBlank()) {
      return env.trim();
    }
    String dotEnvValue = loadDotEnv().get(key);
    if (dotEnvValue != null && !dotEnvValue.isBlank()) {
      return dotEnvValue.trim();
    }
    return defaultValue;
  }

  /** Tải tệp .env tại thư mục làm việc hiện tại nếu tồn tại. */
  private static Map<String, String> loadDotEnv() {
    Map<String, String> cached = cachedDotEnv;
    if (cached != null) {
      return cached;
    }
    Path envFile = Path.of(".env");
    if (!Files.isRegularFile(envFile)) {
      cachedDotEnv = Collections.emptyMap();
      return cachedDotEnv;
    }
    Map<String, String> parsed = new HashMap<>();
    try {
      for (String rawLine : Files.readAllLines(envFile, StandardCharsets.UTF_8)) {
        String line = rawLine.trim();
        if (line.isEmpty() || line.startsWith("#")) {
          continue;
        }
        int sep = line.indexOf('=');
        if (sep <= 0) {
          continue;
        }
        String k = line.substring(0, sep).trim();
        String v = line.substring(sep + 1).trim();
        if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
          v = v.substring(1, v.length() - 1);
        }
        parsed.put(k, v);
      }
    } catch (IOException ignored) {
      return Collections.emptyMap();
    }
    cachedDotEnv = Collections.unmodifiableMap(parsed);
    return cachedDotEnv;
  }
}
