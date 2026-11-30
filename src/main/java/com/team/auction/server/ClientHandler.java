package com.team.auction.server;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.observer.AuctionEventManager;
import com.team.auction.util.JsonHelper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Mục tiêu: Xử lý giao tiếp NDJSON hai chiều trên một kết nối Socket của Client.
 * Lý do: Đọc từng dòng JSON Request, định tuyến qua RequestRouter và gửi Response/Push an toàn luồng.
 * Triển khai: Dùng BufferedReader/PrintWriter UTF-8 và synchronized send(Response).
 */
public class ClientHandler implements Runnable {

  private final Socket socket;
  private final RequestRouter router;
  private final AuctionEventManager eventManager;
  private final Session session = new Session();
  private PrintWriter out;

  /** Khởi tạo bộ xử lý kết nối Socket cho một Client. */
  public ClientHandler(Socket socket, RequestRouter router, AuctionEventManager eventManager) {
    this.socket = socket;
    this.router = router;
    this.eventManager = eventManager;
  }

  /** Lắng nghe từng dòng JSON Request từ Client, định tuyến và gửi lại Response. */
  @Override
  public void run() {
    try (BufferedReader in = new BufferedReader(
        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        PrintWriter writer = new PrintWriter(
            new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
      this.out = writer;
      String line;
      while ((line = in.readLine()) != null) {
        if (line.isBlank()) {
          send(Response.error("UNKNOWN", "Request không hợp lệ", null));
          continue;
        }
        try {
          Request req = JsonHelper.fromJson(line, Request.class);
          Response res = router.route(req, session);
          send(res);
        } catch (Exception e) {
          send(Response.error("UNKNOWN", "Lỗi parse: " + e.getMessage(), null));
        }
      }
    } catch (IOException ignored) {
      // Client ngắt kết nối
    } finally {
      close();
    }
  }

  /** Gửi đối tượng Response dạng JSON về Client một cách an toàn luồng. */
  public synchronized void send(Response response) {
    if (out != null && response != null) {
      out.println(JsonHelper.toJson(response));
    }
  }

  /** Hủy đăng ký sự kiện và đóng kết nối Socket của Client. */
  public void close() {
    if (eventManager != null) {
      eventManager.unsubscribeAll(this);
    }
    try {
      if (!socket.isClosed()) {
        socket.close();
      }
    } catch (IOException ignored) {
      // Bỏ qua lỗi khi đóng socket
    }
  }
}
