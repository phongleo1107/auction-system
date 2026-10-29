package com.team.auction.observer;

/**
 * Mục đích: Giao diện cho chủ thể phát tín hiệu sự kiện (Subject trong mô hình Observer).
 * Lý do: Đăng ký, hủy đăng ký và phát thông báo đồng loạt đến tất cả các Observer đang theo dõi.
 * Triển khai: Định nghĩa 3 phương thức cốt lõi: addObserver, removeObserver và notifyObservers.
 */
public interface Subject {

  /**
   * Mục đích: Đăng ký một Observer mới vào danh sách lắng nghe.
   * Lý do: Cho phép các ClientHandler đăng ký nhận tin khi có thay đổi giá.
   * Triển khai: Lớp triển khai thêm observer vào danh sách (List hoặc Set).
   */
  void addObserver(Observer observer);

  /**
   * Mục đích: Hủy đăng ký một Observer khỏi danh sách.
   * Lý do: Dọn dẹp kết nối khi client ngắt kết nối để tránh rò rỉ bộ nhớ.
   * Triển khai: Lớp triển khai xóa observer khỏi danh sách.
   */
  void removeObserver(Observer observer);

  /**
   * Mục đích: Phát thông báo sự kiện đến toàn bộ các Observer đã đăng ký.
   * Lý do: Broadcast biến động giá phiên đấu giá đến tất cả người dùng đang xem.
   * Triển khai: Duyệt qua danh sách Observer và gọi phương thức observer.update(event).
   */
  void notifyObservers(Object event);
}
