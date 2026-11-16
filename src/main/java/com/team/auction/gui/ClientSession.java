package com.team.auction.gui;

import com.team.auction.model.User;
import com.team.auction.network.client.ServerConnection;
import java.io.IOException;

/**
 * Mục đích: Quản lý phiên làm việc của Client, giữ kết nối Socket duy nhất
 * và lưu trữ thông tin người dùng đang đăng nhập.
 * Lý do: Đảm bảo toàn bộ ứng dụng Client chia sẻ đúng 1 kết nối mạng và nhận diện danh tính người dùng.
 * Triển khai: Singleton holder với các phương thức static dùng chung cho toàn bộ tầng GUI.
 */
public class ClientSession {
  private static final ServerConnection connection = new ServerConnection();
  private static User currentUser;

  private ClientSession() {}

  /**
   * Lấy kết nối ServerConnection dùng chung.
   */
  public static ServerConnection getConnection() {
    return connection;
  }

  /**
   * Đảm bảo Socket đã được kết nối tới Server.
   */
  public static void ensureConnected(String host, int port) throws IOException {
    if (!connection.isConnected()) {
      connection.connect(host, port);
    }
  }

  /**
   * Lấy thông tin người dùng hiện tại đang đăng nhập.
   */
  public static User getCurrentUser() {
    return currentUser;
  }

  /**
   * Gán thông tin người dùng sau khi đăng nhập thành công.
   */
  public static void setCurrentUser(User user) {
    currentUser = user;
  }

  /**
   * Đóng kết nối khi người dùng đăng xuất hoặc tắt app.
   */
  public static void disconnect() {
    connection.disconnect();
    currentUser = null;
  }
}
