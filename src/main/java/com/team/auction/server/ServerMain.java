package com.team.auction.server;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.config.AppConfig;
import com.team.auction.persistence.db.DatabaseConnection;
import com.team.auction.protocol.Response;
import com.team.auction.server.observer.AuctionEventManager;
import com.team.auction.service.AuctionManager;
import com.team.auction.util.AppLogger;
import com.team.auction.util.JsonHelper;

/**
 * Mục tiêu: Điểm khởi chạy chính của Server TCP JSON.
 * Lý do: Nạp dữ liệu mẫu, khởi động scheduler vòng đời phiên, bộ định tuyến và lắng nghe nhiều Client qua LAN.
 * Triển khai: Bind 0.0.0.0, dùng ExecutorService có đặt tên luồng và đăng ký ShutdownHook để dừng an toàn.
 */
public class ServerMain {

  private static final Logger log = AppLogger.get(ServerMain.class);
  private static final int BACKLOG = 50; // Số lượng kết nối chờ tối đa
  private static final String DATABASE_CONNECTION_CLASS = "com.team.auction.persistence.db.DatabaseConnection"; // Lớp kết nối DB, có thể thay đổi trong cấu hình
  
  private volatile boolean running;
  private volatile boolean databaseConnected;
  private volatile int boundPort = -1; // Cổng thực tế mà Server đang lắng nghe, -1 nếu chưa bind thành công
  private ServerSocket serverSocket;
  private ExecutorService pool;
  private RequestRouter router;
  private AuctionEventManager eventManager;

  /**
   * Mục tiêu: Điểm khởi chạy ứng dụng Server theo cổng cấu hình.
   * Lý do: Cho phép chạy Server trực tiếp qua Maven hoặc file server.jar.
   * Triển khai: Tạo ServerMain, đăng ký ShutdownHook và gọi start(AppConfig.getServerPort()).
   */

  public static void main(String[] args) {
    configureStorage();
    ServerMain server = new ServerMain();
    Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "server-shutdown"));
    server.start(AppConfig.getServerPort());
  }

  /**
   * Mục tiêu: Cấu hình tầng lưu trữ MySQL (JDBC) mặc định khi khởi chạy Server thực tế.
   * Lý do: Đảm bảo dữ liệu bền vững qua MySQL, đồng thời cho phép chuyển STORAGE_MODE=memory khi cần.
   * Triển khai: Kiểm tra AppConfig.getStorageMode(), test kết nối MySQL và gọi DatabaseConnection.configureServices().
   */
  public static void configureStorage() {
    String mode = AppConfig.getStorageMode();
    if ("memory".equalsIgnoreCase(mode)) {
      DatabaseConnection.resetDefault();
      log.info("Khởi chạy Server với chế độ lưu trữ In-Memory (STORAGE_MODE=memory)");
      return;
    }

    DatabaseConnection db = DatabaseConnection.fromConfig();
    if (!db.testConnection()) {
      String message = "Không thể kết nối MySQL tại " + db.getUrl()
          + ". Hãy chạy 'docker compose up -d' để khởi động MySQL hoặc đặt STORAGE_MODE=memory.";
      log.severe(message);
      throw new IllegalStateException(message);
    }

    DatabaseConnection.configureServices(db);
    log.info("Đã kết nối MySQL JDBC thành công tại " + db.getUrl());
  }

  /**
   * Mục tiêu: Khởi tạo dữ liệu, scheduler, bộ định tuyến và lắng nghe kết nối Client trên cổng chỉ định.
   * Lý do: Cung cấp điểm khởi động chuẩn cho môi trường chạy thực tế.
   * Triển khai: Ủy quyền cho start(port, new RequestRouter(), new AuctionEventManager()).
   */
  public void start(int port) {
    start(port, new RequestRouter(), new AuctionEventManager());
  }

  public void start(int port, RequestRouter customRouter, AuctionEventManager customEventManager) {
    start(port, customRouter, customEventManager, AppConfig.SERVER_MAX_THREADS);
  }

  /**
   * Mục tiêu: Khởi chạy Server với bộ định tuyến, bộ quản lý sự kiện và giới hạn Client tùy chỉnh.
   * Lý do: Cho phép kiểm soát sức chứa kết nối và từ chối rõ ràng bằng JSON ERROR khi Server đầy.
   * Triển khai: Dùng ThreadPoolExecutor với SynchronousQueue + AbortPolicy thay cho hàng đợi vô hạn.
   */

  public void start(int port, RequestRouter customRouter, AuctionEventManager customEventManager, int maxClients) {
    this.router = customRouter != null ? customRouter : new RequestRouter();
    this.eventManager = customEventManager != null ? customEventManager : new AuctionEventManager();
    int limit = maxClients > 0 ? maxClients : AppConfig.SERVER_MAX_THREADS;

    initializeStorage();

    AuctionManager.getInstance().addObserver(this.eventManager);

    try {
      AuctionManager.getInstance().startLifecycleScheduler();

    } catch (UnsupportedOperationException e) {
      log.warning("Bỏ qua LifecycleScheduler (chưa triển khai): " + e.getMessage());

    }

    pool = new ThreadPoolExecutor(
      0,
      limit,
      60L,
      TimeUnit.SECONDS,
      new SynchronousQueue<>(),
      namedFactory("client-"),
      new ThreadPoolExecutor.AbortPolicy()); // Từ chối client mới khi đầy

    running = true;

    try (ServerSocket ss = new ServerSocket(port, BACKLOG, InetAddress.getByName("0.0.0.0"))) {
      this.serverSocket = ss;
      this.boundPort = ss.getLocalPort();

      log.info("Server đang lắng nghe tại 0.0.0.0: " + boundPort 
          + " (LAN IP: " + resolveLocalIp() + ":" + boundPort
          + ", maxThreads=" + limit + ")");

      while (running) {
        Socket client = ss.accept();
        log.info("Client kết nối: " + client.getRemoteSocketAddress());

        try {
          pool.submit(new ClientHandler(client, this.router, this.eventManager));

        } catch (RuntimeException e) {
          log.warning("Từ chối client " + client.getRemoteSocketAddress() + ": " + e.getMessage());
          rejectClient(client, "Server quá tải, vui lòng thử lại sau");

        }      
      }

    } catch (IOException e) {
      if (running) {
        log.severe("Lỗi ServerSocket: " + e.getMessage());
      }

    } finally {
      running = false;
    }
  }

  /**
   * Mục tiêu: Dừng ServerSocket và tắt thread pool xử lý kết nối một cách an toàn.
   * Lý do: Tránh treo tiến trình hoặc rò rỉ cổng khi dừng Server bằng Ctrl+C hoặc kết thúc test.
   * Triển khai: Đặt running = false, đóng ServerSocket, gọi shutdown() + awaitTermination() rồi shutdownNow().
   */
  
  public void stop() {
    running = false;
    try {
      if (serverSocket != null && !serverSocket.isClosed()) {
        serverSocket.close();
      }

    } catch (IOException ignored) {
      // Bỏ qua lỗi khi dừng server

    }
    if (pool != null) {
      pool.shutdownNow();
      try {
        if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
          pool.shutdownNow();
        }

      } catch (InterruptedException e) {
        pool.shutdownNow();
        Thread.currentThread().interrupt();

      }
    }
  }

    /**
   * Mục tiêu: Lấy số cổng thực tế Server đang lắng nghe.
   * Lý do: Hữu ích khi khởi chạy với port 0 trong kiểm thử tự động để lấy cổng OS cấp.
   * Triển khai: Trả về trường boundPort (-1 nếu chưa bind).
   */
  public int getBoundPort() {
    return boundPort;
  }
  /**
   * Mục tiêu: Kiểm tra Server có đang ở trạng thái chạy hay không.
   * Lý do: Hỗ trợ kiểm tra trạng thái sẵn sàng khi khởi chạy trong luồng nền.
   * Triển khai: Trả về cờ volatile running và kiểm tra boundPort > 0.
   */
  public boolean isRunning() {
    return running && boundPort > 0;
  }

   /**
   * Mục tiêu: Lấy AuctionEventManager hiện đang gắn với Server.
   * Lý do: Cho phép kiểm thử kích hoạt hoặc kiểm tra sự kiện realtime.
   * Triển khai: Trả về trường eventManager.
   */
  public AuctionEventManager getEventManager() {
    return eventManager;
  }

  /**
   * Mục tiêu: Kiểm tra trạng thái kết nối MySQL khi Server khởi động.
   * Lý do: Hỗ trợ giám sát chế độ lưu trữ (MySQL hay In-Memory) và kiểm thử tự động.
   * Triển khai: Trả về cờ volatile databaseConnected được cập nhật trong initializeStorage().
   */
  public boolean isDatabaseConnected() {
    return databaseConnected;
  }


  /**
   * Mục tiêu: Kiểm tra kết nối MySQL (DatabaseConnection) và chạy DataSeeder khi khởi động Server.
   * Lý do: Đảm bảo tầng lưu trữ và dữ liệu mẫu sẵn sàng trước khi mở cổng nhận Client.
   * Triển khai: Kiểm tra DatabaseConnection an toàn (tương thích cả chế độ In-Memory) rồi gọi DataSeeder.run().
   */

  protected void initializeStorage() {
    this.databaseConnected = checkDatabaseConnection();
    try {
      DataSeeder.run();

    } catch (UnsupportedOperationException e) {
      log.warning("Bỏ qua DataSeeder (chưa triển khai): " + e.getMessage());

    } catch (RuntimeException e) {
      log.warning("Lỗi khi chạy DataSeeder: " + e.getMessage());

    }
  }


  private boolean checkDatabaseConnection() {
    try {
      Class<?> dbClass = Class.forName(DATABASE_CONNECTION_CLASS);
      try {
        Method testMethod = dbClass.getMethod("testConnection");
        Object result = testMethod.invoke(null);
        boolean ok = Boolean.TRUE.equals(result);

        if (ok) {
          log.info("Kết nối MySQL (DatabaseConnection) thành công.");

        } else {
          log.warning("DatabaseConnection.testConnection() trả về false — tiếp tục ở chế độ dự phòng.");

        }
        return ok;

      } catch (NoSuchMethodException ignored) {
        Method getConnMethod = dbClass.getMethod("getConnection");

        try (Connection conn = (Connection) getConnMethod.invoke(null)) {
          boolean ok = conn != null && !conn.isClosed();

          if (ok) {
            log.info("Kết nối MySQL (DatabaseConnection) thành công.");

          }
          return ok;

        }
      }

    } catch (ClassNotFoundException e) {
      log.info("Chưa có DatabaseConnection (MySQL) — Server khởi động ở chế độ In-Memory.");
      return false;

    } catch (InvocationTargetException e) {
      Throwable cause = e.getTargetException() != null ? e.getTargetException() : e;
      log.warning("Không thể kết nối MySQL (DatabaseConnection): " + cause.getMessage()
          + " — tiếp tục ở chế độ dự phòng.");
      return false;

    } catch (Exception e) {
      log.warning("Không thể kiểm tra DatabaseConnection: " + e.getMessage());
      return false;
      
    }
  }


  private static ThreadFactory namedFactory(String prefix) {
    AtomicInteger seq = new AtomicInteger();
    return r -> {
      Thread t = new Thread(r, prefix + seq.incrementAndGet());
      t.setDaemon(false);
      return t;
    };
  }

  private static String resolveLocalIp() {
    try {
      return InetAddress.getLocalHost().getHostAddress();

    } catch (Exception e) {
      return "127.0.0.1";

    }
  }

  private static void closeQuietly(Socket socket) {
    try {
      if (socket != null && !socket.isClosed()) {
        socket.close();
      }
      
    } catch (IOException ignored) {
      // Bỏ qua lỗi khi đóng socket

    }
  }

  private static void rejectClient(Socket client, String reason) {
    try (PrintWriter out = new PrintWriter(
        new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true)) {
      out.println(JsonHelper.toJson(Response.error("SERVER_BUSY", reason, null)));

    } catch (IOException ignored) {
      // Bỏ qua lỗi nếu client đã đóng sớm
    
    } finally {
      closeQuietly(client);
    
    }
  }
}
