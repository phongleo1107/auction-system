package com.team.auction.network.server;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.util.Observable;
import java.util.Observer;

import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;

public class ClientHandler implements Runnable, Observer {
    private final Socket socket;
    private final Server server;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private volatile boolean running;

  /**
   * Mục đích: Khởi tạo ClientHandler với socket kết nối và đối tượng Server cha.
   * Lý do: Lưu giữ thông tin socket để khởi tạo luồng I/O và liên kết với Server.
   * Triển khai: Gán socket và server vào thuộc tính thành viên.
   */
  public ClientHandler(Socket socket, Server server) {
    this.socket = socket;
    this.server = server;
    //update CLientHandler de dong goi su kien thanh Response(true, "BROADCAST_UPDATE", event) va gui ve client qua sendResponse()
    //bỏ khởi tạo in/out ở đây, sẽ khởi tạo trong run() để tránh lỗi khi socket chưa sẵn sàng
  }

        try {
            this.out = new ObjectOutputStream(socket.getOutputStream());
            this.out.flush();
            this.in = new ObjectInputStream(socket.getInputStream());
        } catch (IOException e) {
            this.running = false;
            System.err.println("Lỗi khởi tạo luồng I/O trong ClientHandler: " + e.getMessage());
        }
    }
  }

  /**
   * Mục đích: Điều phối xử lý nghiệp vụ theo loại Request từ client.
   * Lý do: Tách nhỏ các nhánh hành động (LOGIN, REGISTER, GET_AUCTIONS, PLACE_BID).
   * Triển khai: Dùng switch-case trên request.getAction() và gọi sang AuctionManager.
   */
  protected Response handleRequest(Request request) {
    // Dựa vào request.getAction() để xử lý (ví dụ "PING", "LOGIN", "PLACE_BID"...)
    AuctionManager manager = AuctionManager.getInstance();
    String action = request.getAction();
    try {
      switch (action) {
        case "PING" -> {
            return new Response(true, "PONG");
            }
        
        case "LOGIN" -> {
            Object[] creds = (Object[]) request.getPayload();
            String username = (String) creds[0];
            String password = (String) creds[1];
            var user = manager.findUserByUsername(username);
            if (user.isPresent() && user.get().getPassword().equals(password)) {
                return new Response(true, "Đăng nhập thành công ", user.get());
            } else {
                return new Response(false, "Sai tên đăng nhập hoặc mật khẩu");
            } }

        case "GET_AUCTIONS" -> {
            return new Response(true, "OK", manager.getAllAuctions());
            }

        case "PLACE_BID" -> {
            Object[] args = (Object[]) request.getPayload(); // payload là mảng [auctionId, bidderId, amount]
            String auctionId = (String) args[0];
            String bidderId = (String) args[1];
            double bidAmount = (double) args[2];
            manager.placeBid(auctionId, bidderId, bidAmount);
            return new Response(true, "Đặt giá thành công");
            }

        default -> {
            return new Response(false, "Hành động không hợp lệ: " + action);
            }
      }
    } catch (Exception e) {
      return new Response(false, e.getMessage());

    protected void handleRequest(Object request) {
        // Điều chỉnh theo lớp Request / Command cụ thể của nhóm (nếu Server có phương thức xử lý riêng)
        if (server != null) {
            // Ví dụ: server.handleClientRequest(request, this);
        }
    }

    public synchronized void sendMessage(Object message) {
        if (!running || out == null || socket == null || socket.isClosed()) {
            return;
        }
        try {
            out.writeObject(message);
            out.flush();
        } catch (IOException e) {
            System.err.println("Lỗi gửi dữ liệu tới client: " + e.getMessage());
            close();
        }
    }

    @Override
    public void update(Observable o, Object arg) {
        sendMessage(arg);
    }

    public void close() {
        running = false;
        try {
            if (in != null) {
                in.close();
            }
        } catch (IOException ignored) {
        }
        try {
            if (out != null) {
                out.close();
            }
        } catch (IOException ignored) {
        }
        try {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }
}