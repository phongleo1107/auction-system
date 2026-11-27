package com.team.auction.network.server;

import java.io.IOException; 
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import com.team.auction.observer.Observer;
import com.team.auction.observer.Subject;

/**
 * Mục đích: Điểm khởi chạy và quản lý Server Socket lắng nghe kết nối từ các Client.
 * Lý do: Đóng vai trò máy chủ tiếp nhận kết nối TCP tập trung cho toàn bộ hệ thống đấu giá.
 * Triển khai: Mở ServerSocket, lặp lắng nghe accept() và tạo Thread chạy ClientHandler cho từng kết nối.
 * Implements Subject để broadcast sự kiện realtime đến tất cả ClientHandler đã đăng ký.
 */

public class Server implements Subject{
  private int port; // Cổng lắng nghe của server
  private volatile ServerStatus status = ServerStatus.CLOSED; // trạng thái của Server, mặc định là CLOSED
  private ServerSocket serverSocket; // Socket máy chủ TCP
  private final Object lifecycleLock = new Object(); // Bảo vệ các chuyển đổi vòng đời Server
  private final List<ClientHandler> clients = new ArrayList<>(); // Danh sách các client đang kết nối
  private final List<Observer> observers = new ArrayList<>(); // Danh sách Observer nhận broadcast realtime

  /**
   * Mục đích: Khởi tạo đối tượng Server mặc định.
   * Lý do: Cho phép khởi tạo trước khi cấu hình cổng kết nối.
   * Triển khai: Constructor mặc định.
   */

  public Server() {}

  /**
    * Mục đích: Bắt đầu lắng nghe kết nối Client trên cổng được chỉ định.
    * Lý do: Cho phép Server tiếp nhận các kết nối TCP để phục vụ hệ thống đấu giá.
    * Triển khai: Mở ServerSocket, chuyển trạng thái sang RUNNING và xử lý từng kết nối
    * trong vòng lặp cho đến khi Server được yêu cầu dừng hoặc xảy ra lỗi I/O.
  */

  public void start(int port) throws IOException {
    synchronized (lifecycleLock) {
        if (status != ServerStatus.CLOSED) {
            throw new IllegalStateException("Server chưa ở trạng thái CLOSED.");
        }

        status = ServerStatus.STARTING;
        this.port = port;

        try {
            serverSocket = new ServerSocket(port);
            status = ServerStatus.RUNNING;
        } catch (IOException e) {
            status = ServerStatus.CLOSED;
            throw e;
        }
    }
    // Nhả lifecycleLock trước accept() để stop() có thể đóng socket đang chờ kết nối.
    try {
        while (status == ServerStatus.RUNNING) {
            try {
                Socket clientSocket = serverSocket.accept();
                if (status != ServerStatus.RUNNING) {
                    clientSocket.close();
                    break;
                }

                ClientHandler handler = new ClientHandler(clientSocket, this);

                synchronized (clients) {
                    clients.add(handler);
                }

                addObserver(handler);
                new Thread(handler).start();
            } catch (IOException e) {
                if (status == ServerStatus.CLOSING) {
                    break; // stop() đóng ServerSocket để đánh thức accept()
                }

                throw e; // lỗi bất ngờ khi Server vẫn đang chạy
            }
        }
    } finally {
        synchronized (lifecycleLock) {
            if (serverSocket != null && !serverSocket.isClosed()) {
                try {
                    serverSocket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            status = ServerStatus.CLOSED;
            serverSocket = null;
        }
    }
}

  /**
   * Mục đích: Yêu cầu Server dừng nhận kết nối mới.
   * Lý do: Giải phóng socket lắng nghe và kết thúc vòng lặp accept() an toàn.
   * Triển khai: Chuyển trạng thái sang CLOSING, đóng ServerSocket nếu đang mở;
   * luồng start() sẽ hoàn tất việc chuyển trạng thái sang CLOSED.
   */
  public void stop() {
    synchronized (lifecycleLock) {
        if (status == ServerStatus.CLOSED) {
            return;
        }

        status = ServerStatus.CLOSING;

        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            // Có thể log lỗi; trạng thái cuối được cập nhật khi start() thoát.
            e.printStackTrace();
        }
    }
  }

  /**
   * Mục đích: Hủy đăng ký client khi client ngắt kết nối.
   * Lý do: Quản lý chính xác danh sách kết nối còn hoạt động.
   * Triển khai: Xóa ClientHandler khỏi danh sách clients.
   */
  public void removeClient(ClientHandler handler) {
    synchronized (clients) {
      clients.remove(handler);
    }
    removeObserver(handler); // Hủy đăng ký Observer khi client ngắt kết nối
  }

  /**
   * Mục đích: Kiểm tra trạng thái hoạt động của server.
   * Lý do: Biết được server đang mở hay đã dừng.
   * Triển khai: Trả về true khi trạng thái hiện tại là RUNNING.
   */
  public boolean isRunning() {
    return status == ServerStatus.RUNNING;
  }

  /**
   * Mục đích: Đăng ký một Observer (ClientHandler) vào danh sách nhận broadcast.
   * Lý do: Mỗi client kết nối mới cần lắng nghe sự kiện cập nhật giá realtime.
   * Triển khai: Thêm observer vào danh sách observers với đồng bộ hóa.
   */

  @Override 
  public synchronized void addObserver(Observer observer) {
    if (observer != null && !observers.contains(observer)) {
      observers.add(observer);
    }
  }

  /**
   * Mục đích: Hủy đăng ký Observer khỏi danh sách nhận broadcast.
   * Lý do: Dọn dẹp khi client ngắt kết nối để tránh rò rỉ bộ nhớ.
   * Triển khai: Xóa observer khỏi danh sách với đồng bộ hóa.
   */

  @Override
  public synchronized void removeObserver(Observer observer) {
    observers.remove(observer);
  }

  /**
   * Mục đích: Phát thông báo sự kiện đến toàn bộ Observer đã đăng ký.
   * Lý do: Broadcast biến động giá phiên đấu giá đến tất cả người dùng đang xem.
   * Triển khai: Duyệt qua bản sao danh sách Observer và gọi observer.update(event).
   */

  @Override 
  public void notifyObservers(Object event) {
    List<Observer> snapshot;
    synchronized (this) {
      snapshot = new ArrayList<>(observers);
    }
    
    for (Observer observer : snapshot) {
      observer.update(event);
    }
  }
}
