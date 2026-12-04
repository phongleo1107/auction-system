package com.team.auction.server;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.config.AppConfig;
import com.team.auction.server.observer.AuctionEventManager;
import com.team.auction.service.AuctionManager;
import com.team.auction.util.AppLogger;

/**
 * Mục tiêu: Điểm khởi chạy chính của Server TCP JSON.
 * Lý do: Nạp dữ liệu mẫu, khởi động scheduler vòng đời phiên, bộ định tuyến và lắng nghe nhiều Client qua LAN.
 * Triển khai: Bind 0.0.0.0, dùng ExecutorService có đặt tên luồng và đăng ký ShutdownHook để dừng an toàn.
 */
public class ServerMain {

  private static final Logger log = AppLogger.get(ServerMain.class);
  private static final int BACKLOG = 50; // Số lượng kết nối chờ tối đa
  
  private volatile boolean running;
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
    ServerMain server = new ServerMain();
    Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "server-shutdown"));
    server.start(AppConfig.getServerPort());
  }

  /**
   * Mục tiêu: Khởi tạo dữ liệu, scheduler, bộ định tuyến và lắng nghe kết nối Client trên cổng chỉ định.
   * Lý do: Cung cấp điểm khởi động chuẩn cho môi trường chạy thực tế.
   * Triển khai: Ủy quyền cho start(port, new RequestRouter(), new AuctionEventManager()).
   */

  public void start(int port) {
    start(port, new RequestRouter(), new AuctionEventManager());
  }

  /**
   * Mục tiêu: Khởi chạy Server với RequestRouter và AuctionEventManager được chỉ định.
   * Lý do: Hỗ trợ truyền thành phần tùy chỉnh hoặc mock khi viết kiểm thử tích hợp mạng.
   * Triển khai: Chạy DataSeeder, gắn Observer, bật LifecycleScheduler, bind 0.0.0.0 và accept Client.
   */

  public void start(int port, RequestRouter customRouter, AuctionEventManager customEventManager) {
    this.router = customRouter != null ? customRouter : new RequestRouter();
    this.eventManager = customEventManager != null ? customEventManager : new AuctionEventManager();

    try {
      DataSeeder.run();

    } catch (UnsupportedOperationException e) {
      log.warning("Bỏ qua DataSeeder (chưa triển khai): " + e.getMessage());

    }

    AuctionManager.getInstance().addObserver(this.eventManager);

    try {
      AuctionManager.getInstance().startLifecycleScheduler();

    } catch (UnsupportedOperationException e) {
      log.warning("Bỏ qua LifecycleScheduler (chưa triển khai): " + e.getMessage());

    }

    pool = Executors.newFixedThreadPool(AppConfig.SERVER_MAX_THREADS, namedFactory("client-"));
    running = true;

    try (ServerSocket ss = new ServerSocket(port, BACKLOG, InetAddress.getByName("0.0.0.0"))) {
      this.serverSocket = ss;
      this.boundPort = ss.getLocalPort();

      log.info("Server đang lắng nghe tại 0.0.0.0: " + boundPort 
          + " (LAN IP: " + resolveLocalIp() + ":" + boundPort
          + ", maxThreads=" + AppConfig.SERVER_MAX_THREADS + ")");

      while (running) {
        Socket client = ss.accept();
        log.info("Client kết nối: " + client.getRemoteSocketAddress());
        try {
          pool.submit(new ClientHandler(client, router, eventManager));

        } catch (RuntimeException e) {
          log.warning("Từ chối client " + client.getRemoteSocketAddress() + ": " + e.getMessage());
          closeQuietly(client);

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
}
