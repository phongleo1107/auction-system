package com.team.auction.network.server;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import com.team.auction.model.Auction;
import com.team.auction.network.protocol.PlaceBidPayload;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.observer.Observer;
import com.team.auction.service.AuctionManager;
/**
 * Mục đích: Quản lý và xử lý giao tiếp 2 chiều với một Client cụ thể trên một luồng riêng.
 * Lý do: Đảm bảo đa luồng phục vụ đồng thời nhiều Client mà không gây nghẽn Server.
 * Triển khai: Implements Runnable và Observer, đọc Request từ stream, gửi lại Response và nhận broadcast qua update().
 */
public class ClientHandler implements Runnable, Observer {
  private Socket socket;
  private Server server;
  private ObjectOutputStream out;
  private ObjectInputStream in;
  private volatile boolean running;
  private static final long MAX_STREAM_BYTES = 1_048_576;
  // =========================================================================
  // - socket: Socket (Kết nối TCP tới Client)
  // - server: Server (Tham chiếu tới Server cha)
  // - out: ObjectOutputStream (Luồng gửi đối tượng tới Client)
  // - in: ObjectInputStream (Luồng nhận đối tượng từ Client)
  // - running: volatile boolean (Cờ kiểm soát vòng lặp xử lý Client)
  // =========================================================================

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

  /**
   * Mục đích: Vòng đời chính của luồng xử lý kết nối client.
   * Lý do: Liên tục đọc các Request gửi từ Client cho đến khi ngắt kết nối.
   * Triển khai: Khởi tạo luồng ObjectOutputStream/ObjectInputStream, lặp đọc Request và gọi handleRequest.
   */
  @Override
  public void run() {
    // 1. Mở ObjectOutputStream (nhớ flush()) và ObjectInputStream từ socket
    // 2. Vòng lặp while(running): đọc object, nếu là Request -> handleRequest() -> sendResponse()
    // 3. Trong khối finally: gọi close() để giải phóng tài nguyên
    running = true;
    try {
      out = new ObjectOutputStream(socket.getOutputStream());
      out.flush();
      in = new ObjectInputStream(socket.getInputStream());

      // Lọc class trước khi server đọc object
      in.setObjectInputFilter(info -> {
        if (info.depth() > 5 || info.arrayLength() > 3) {
          return ObjectInputFilter.Status.REJECTED;
        }

        Class<?> type = info.serialClass();

        if (type == null) {
          return ObjectInputFilter.Status.UNDECIDED;
        }

        if (type == Request.class || type == PlaceBidPayload.class || type == String.class || type == Object[].class) {
          return ObjectInputFilter.Status.ALLOWED;
        }

        return ObjectInputFilter.Status.REJECTED;
      });


      while (running) {
        Object obj = in.readObject();
        if (obj instanceof Request) {
          Response response = handleRequest((Request) obj);
          sendResponse(response);
        }
      }
    } catch (IOException | ClassNotFoundException e) {
      // Client ngắt kết nối
    } finally {
      close();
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
            /*Object[] args = (Object[]) request.getPayload(); // payload là mảng [auctionId, bidderUsername, amount]
            String auctionId = (String) args[0];
            String bidderUsername = (String) args[1];
            double bidAmount = (double) args[2];
            manager.placeBid(auctionId, bidderUsername, bidAmount);
            Chưa kiểm tra được các trường hợp payload null, không phải Object[], mảng rỗng/thiếu phần tử, auctionId hoặc username sai kiểu,
            amount không phải số hoặc null, auction hoặc user không tồn tại, bidder không đủ tiền, bidAmount không hợp lệ, ...
            */

            Object payload = request.getPayload(); // payload là mảng [auctionId, bidderUsername, amount]

            if (!(payload instanceof PlaceBidPayload bid)) { // kiểm tra payload có đúng dạng PlaceBidPayload hay không
              return new Response(false, "Payload PLACE_BID không đúng định dạng");
            }

            if (bid.auctionId() == null 
                  || bid.auctionId().isBlank() 
                  || bid.bidderUsername() == null 
                  || bid.bidderUsername().isBlank() 
                  || !(Double.isFinite(bid.amount()))) {
                return new Response(false, "Thông tin đặt giá không hợp lệ");
            }

            manager.placeBid(bid.auctionId(), bid.bidderUsername(),  bid.amount());

            // lấy auction vừa cập nhật để broadcast giá mới đến tất cả client
            Auction updatedAuction = manager.getAuction(bid.auctionId()).orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đấu giá với ID: " + bid.auctionId()));

            server.notifyObservers(updatedAuction); // broadcast giá mới đến tất cả client
            
            return new Response(true, "Đặt giá thành công");
            }

        default -> {
            return new Response(false, "Hành động không hợp lệ: " + action);
            }
      }
    } catch (Exception e) {
      return new Response(false, e.getMessage());
    }
  }

  /**
   * Mục đích: Gửi một gói tin Response về cho Client qua Socket.
   * Lý do: Phản hồi kết quả xử lý cho Client ngay sau khi nhận Request.
   * Triển khai: Đồng bộ hóa ghi đối tượng response vào ObjectOutputStream và gọi flush().
   */
  public synchronized void sendResponse(Response response) {
    // update Gửi Response an toàn về cho Client qua ObjectOutputStream
    try {
      if (out != null) {
        out.writeObject(response);
        out.flush();
      }
    } catch (IOException e) {
      System.err.println("Lỗi khi gửi Response về cho Client: " + e.getMessage());
    }
  }

  /**
   * Mục đích: Nhận thông báo sự kiện từ Subject (Observer pattern).
   * Lý do: Tiếp nhận sự kiện cập nhật giá realtime để broadcast ngay về cho Client.
   * Triển khai: Đóng gói sự kiện vào Response và gọi sendResponse().
   */
  @Override
  public void update(Object event) {
    // update Nhận sự kiện từ Subject và gửiResponse về cho Client
    Response broadcastResponse = new Response(true, "BROADCAST_UPDATE", event);
    sendResponse(broadcastResponse);
  }

  /**
   * Mục đích: Đóng socket và dọn dẹp tài nguyên luồng của client.
   * Lý do: Giải phóng bộ nhớ và thông báo cho Server xóa kết nối này.
   * Triển khai: Gán running = false, đóng in/out/socket và gọi server.removeClient(this).
   */
  public void close() {
    running = false;
    try { if (in     != null) in.close();     } catch (IOException e) {}
    try { if (out    != null) out.close();    } catch (IOException e) {}
    try { if (socket != null) socket.close(); } catch (IOException e) {}
    server.removeClient(this);
  }
}
