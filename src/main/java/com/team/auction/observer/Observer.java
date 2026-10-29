package com.team.auction.observer;

/**
 * Mục đích: Giao diện cho các đối tượng quan sát muốn nhận thông báo khi có thay đổi dữ liệu.
 * Lý do: Hiện thực hóa Observer Pattern để ClientHandler nhận tín hiệu broadcast giá mới.
 * Triển khai: Khai báo phương thức update(Object event) để đối tượng quan sát phản hồi sự kiện.
 */
public interface Observer {

  /**
   * Mục đích: Tiếp nhận và xử lý sự kiện thông báo từ Subject.
   * Lý do: Cập nhật giao diện hoặc gửi dữ liệu realtime qua socket tới client.
   * Triển khai: Lớp triển khai (ClientHandler/Controller) đọc event và xử lý tương ứng.
   */
  void update(Object event);
}
