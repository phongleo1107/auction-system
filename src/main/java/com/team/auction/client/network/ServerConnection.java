package com.team.auction.client.network;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.util.JsonHelper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Mục tiêu: Quản lý kết nối TCP Socket dạng NDJSON phía Client.
 * Lý do: Gửi Request JSON đồng bộ và đọc liên tục Response/Push trên luồng nền riêng.
 * Triển khai: Dùng BufferedReader/PrintWriter UTF-8 và luồng reader daemon.
 */
public class ServerConnection {

  private Socket socket;
  private PrintWriter out;
  private BufferedReader in;
  private volatile boolean running;

  /** Thiết lập kết nối TCP Socket tới Server và khởi chạy luồng đọc phản hồi. */
  public void connect(String host, int port, Consumer<Response> onResponse) throws IOException {
    this.socket = new Socket(host, port);
    this.out = new PrintWriter(
        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    this.in = new BufferedReader(
        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    this.running = true;

    Thread reader = new Thread(() -> {
      try {
        String line;
        while (running && (line = in.readLine()) != null) {
          Response res = JsonHelper.fromJson(line, Response.class);
          if (onResponse != null && res != null) {
            onResponse.accept(res);
          }
        }
      } catch (IOException ignored) {
        // Kết nối đã đóng
      }
    }, "client-socket-reader");
    reader.setDaemon(true);
    reader.start();
  }

  /** Gửi đồng bộ một Request dạng JSON qua kết nối Socket hiện tại. */
  public synchronized void send(Request request) {
    if (out != null && request != null) {
      out.println(JsonHelper.toJson(request));
    }
  }

  /** Kiểm tra Socket đã kết nối và chưa bị đóng hay chưa. */
  public boolean isConnected() {
    return socket != null && socket.isConnected() && !socket.isClosed();
  }

  /** Dừng luồng đọc và đóng kết nối Socket tới Server. */
  public void disconnect() {
    running = false;
    try {
      if (socket != null && !socket.isClosed()) {
        socket.close();
      }
    } catch (IOException ignored) {
      // Bỏ qua lỗi khi đóng socket
    }
  }
}
