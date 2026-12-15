package com.team.auction.persistence.db;

import com.team.auction.config.AppConfig;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.persistence.dao.JdbcAuctionDao;
import com.team.auction.persistence.dao.JdbcAutoBidDao;
import com.team.auction.persistence.dao.JdbcBidTransactionDao;
import com.team.auction.persistence.dao.JdbcItemDao;
import com.team.auction.persistence.dao.JdbcUserDao;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Mục tiêu: Quản lý kết nối JDBC tới MySQL an toàn đa luồng và điều phối Transaction theo luồng.
 * Lý do: Tránh dùng chung một Connection static giữa các luồng và đảm bảo tính nguyên tử khi đặt giá.
 * Triển khai: Mở Connection riêng cho từng thao tác qua DriverManager, gắn Transaction vào ThreadLocal khi cần.
 */
public class DatabaseConnection {

  private static volatile DatabaseConnection defaultInstance;
  private static volatile boolean jdbcEnabled = false;

  private final String url;
  private final String username;
  private final String password;
  private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();
  private final ThreadLocal<Integer> transactionDepth = ThreadLocal.withInitial(() -> 0);

  /** Khởi tạo DatabaseConnection với thông tin kết nối chỉ định sẵn. */
  public DatabaseConnection(String url, String username, String password) {
    this.url = Objects.requireNonNull(url, "DB URL không được null");
    this.username = Objects.requireNonNull(username, "DB username không được null");
    this.password = password != null ? password : "";
  }

  /** Tạo DatabaseConnection mới đọc từ cấu hình AppConfig (.env / biến môi trường). */
  public static DatabaseConnection fromConfig() {
    return new DatabaseConnection(
        AppConfig.getDbUrl(),
        AppConfig.getDbUser(),
        AppConfig.getDbPassword());
  }

  /** Lấy thể hiện mặc định của DatabaseConnection (khởi tạo lười từ AppConfig nếu chưa có). */
  public static synchronized DatabaseConnection getDefault() {
    if (defaultInstance == null) {
      defaultInstance = fromConfig();
    }
    return defaultInstance;
  }

  /** Gán thể hiện DatabaseConnection mặc định và bật/tắt cờ sử dụng JDBC Transaction. */
  public static synchronized void setDefault(DatabaseConnection connection, boolean enabled) {
    defaultInstance = connection;
    jdbcEnabled = enabled && connection != null;
  }

  /** Kiểm tra hệ thống hiện có đang bật chế độ lưu trữ JDBC MySQL hay không. */
  public static boolean isJdbcEnabled() {
    return jdbcEnabled && defaultInstance != null;
  }

  /** Đặt lại trạng thái mặc định (tắt cờ JDBC) phục vụ kiểm thử đơn vị In-Memory. */
  public static synchronized void resetDefault() {
    defaultInstance = null;
    jdbcEnabled = false;
  }

  /** Tiêm toàn bộ 5 lớp Jdbc*Dao vào các Service Manager và bật chế độ Transaction JDBC. */
  public static synchronized void configureServices(DatabaseConnection connection) {
    Objects.requireNonNull(connection, "DatabaseConnection không được null");
    setDefault(connection, true);
    UserManager.getInstance().setUserDao(new JdbcUserDao(connection));
    ItemManager.getInstance().setItemDao(new JdbcItemDao(connection));
    AuctionManager.getInstance().setAuctionDao(new JdbcAuctionDao(connection));
    BidManager.getInstance().setBidDao(new JdbcBidTransactionDao(connection));
    BidManager.getInstance().setAutoBidDao(new JdbcAutoBidDao(connection));
  }

  /** Mở một kết nối JDBC mới tới MySQL (người gọi phải tự đóng bằng try-with-resources). */
  public Connection openConnection() throws SQLException {
    return DriverManager.getConnection(url, username, password);
  }

  /** Kiểm tra có thể kết nối tới MySQL với cấu hình hiện tại hay không. */
  public boolean testConnection() {
    try (Connection conn = openConnection()) {
      return conn != null && conn.isValid(3);
    } catch (SQLException e) {
      return false;
    }
  }

  /** Thực thi thao tác JDBC với Connection hiện tại của Transaction hoặc mở Connection mới và tự đóng. */
  public <T> T withConnection(SqlFunction<Connection, T> action) {
    Connection txConn = transactionConnection.get();
    if (txConn != null) {
      try {
        return action.apply(txConn);
      } catch (SQLException e) {
        AuctionException ex = new AuctionException("Lỗi truy vấn cơ sở dữ liệu MySQL: " + e.getMessage());
        ex.initCause(e);
        throw ex;
      }
    }
    try (Connection conn = openConnection()) {
      return action.apply(conn);
    } catch (SQLException e) {
      AuctionException ex = new AuctionException("Lỗi truy vấn cơ sở dữ liệu MySQL: " + e.getMessage());
      ex.initCause(e);
      throw ex;
    }
  }

  /** Thực thi thao tác JDBC không trả về giá trị trên Connection của Transaction hoặc Connection mới. */
  public void withConnectionVoid(SqlConsumer<Connection> action) {
    withConnection(conn -> {
      action.accept(conn);
      return null;
    });
  }

  /** Chạy một khối nghiệp vụ trong JDBC Transaction (hỗ trợ lồng nhau, tự commit hoặc rollback). */
  public <T> T executeInTransaction(Supplier<T> work) {
    int depth = transactionDepth.get();
    if (depth > 0) {
      transactionDepth.set(depth + 1);
      try {
        return work.get();
      } finally {
        transactionDepth.set(depth);
      }
    }

    Connection conn = null;
    boolean originalAutoCommit = true;
    try {
      conn = openConnection();
      originalAutoCommit = conn.getAutoCommit();
      conn.setAutoCommit(false);
      transactionConnection.set(conn);
      transactionDepth.set(1);

      T result = work.get();
      conn.commit();
      return result;
    } catch (RuntimeException e) {
      rollbackQuietly(conn);
      throw e;
    } catch (SQLException e) {
      rollbackQuietly(conn);
      AuctionException ex = new AuctionException("Lỗi giao dịch cơ sở dữ liệu MySQL: " + e.getMessage());
      ex.initCause(e);
      throw ex;
    } finally {
      transactionConnection.remove();
      transactionDepth.remove();
      if (conn != null) {
        try {
          conn.setAutoCommit(originalAutoCommit);
        } catch (SQLException ignored) {
          // Bỏ qua lỗi khôi phục autoCommit trước khi đóng
        }
        try {
          conn.close();
        } catch (SQLException ignored) {
          // Bỏ qua lỗi khi đóng kết nối
        }
      }
    }
  }

  /** Chạy khối nghiệp vụ trong Transaction nếu JDBC đang bật, ngược lại chạy trực tiếp (cho InMemory test). */
  public static <T> T runInTransactionIfEnabled(Supplier<T> work) {
    if (!isJdbcEnabled()) {
      return work.get();
    }
    return getDefault().executeInTransaction(work);
  }

  /** Chạy khối nghiệp vụ void trong Transaction nếu JDBC đang bật. */
  public static void runInTransactionIfEnabled(Runnable work) {
    runInTransactionIfEnabled(() -> {
      work.run();
      return null;
    });
  }

  /** Lấy chuỗi URL JDBC đã cấu hình. */
  public String getUrl() {
    return url;
  }

  /** Lấy tên đăng nhập DB đã cấu hình. */
  public String getUsername() {
    return username;
  }

  private static void rollbackQuietly(Connection conn) {
    if (conn == null) {
      return;
    }
    try {
      conn.rollback();
    } catch (SQLException ignored) {
      // Bỏ qua lỗi rollback phụ
    }
  }

  /** Hàm chức năng JDBC cho phép ném SQLException và trả về kết quả. */
  @FunctionalInterface
  public interface SqlFunction<T, R> {
    R apply(T t) throws SQLException;
  }

  /** Hàm chức năng JDBC cho phép ném SQLException và không trả về giá trị. */
  @FunctionalInterface
  public interface SqlConsumer<T> {
    void accept(T t) throws SQLException;
  }
}
