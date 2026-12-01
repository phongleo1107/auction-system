package com.team.auction.server;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.config.AppConfig;
import com.team.auction.server.observer.AuctionEventManager;
import com.team.auction.service.AuctionManager;
import com.team.auction.util.AppLogger;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Mục tiêu: Điểm khởi chạy chính của Server TCP JSON.
 * Lý do: Nạp dữ liệu mẫu, khởi động bộ định tuyến và lắng nghe kết nối từ nhiều Client.
 * Triển khai: Dùng ExecutorService cố định số luồng và giao từng kết nối cho ClientHandler.
 */
public class ServerMain {

  private static final Logger log = AppLogger.get(ServerMain.class);
  private volatile boolean running;
  private ServerSocket serverSocket;
  private ExecutorService pool;

  /** Điểm khởi chạy ứng dụng Server theo cổng cấu hình. */
  public static void main(String[] args) {
    new ServerMain().start(AppConfig.getServerPort());
  }

  /** Khởi tạo dữ liệu, bộ định tuyến và lắng nghe kết nối Client trên cổng chỉ định. */
  public void start(int port) {
    try {
      DataSeeder.run();
    } catch (UnsupportedOperationException e) {
      log.warning("Bỏ qua DataSeeder (chưa triển khai): " + e.getMessage());
    }
    AuctionEventManager eventManager = new AuctionEventManager();
    AuctionManager.getInstance().addObserver(eventManager);
    RequestRouter router = new RequestRouter();

    pool = Executors.newFixedThreadPool(AppConfig.SERVER_MAX_THREADS);
    running = true;
    try (ServerSocket ss = new ServerSocket(port)) {
      this.serverSocket = ss;
      log.info("Server đang lắng nghe tại cổng " + port);
      while (running) {
        Socket client = ss.accept();
        pool.submit(new ClientHandler(client, router, eventManager));
      }
    } catch (IOException e) {
      if (running) {
        log.severe("Lỗi ServerSocket: " + e.getMessage());
      }
    }
  }

  /** Dừng ServerSocket và tắt thread pool xử lý kết nối. */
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
    }
  }
}
