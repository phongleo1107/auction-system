package com.team.auction.service;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.AuthenticationException;
import com.team.auction.exception.InvalidBidException;
import com.team.auction.model.Auction;
import com.team.auction.model.Bidder;
import com.team.auction.model.User;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục đích: Singleton quản lý toàn bộ dữ liệu người dùng và các phiên đấu giá trong bộ nhớ server.
 * Lý do: Đảm bảo duy nhất một điểm điều phối nghiệp vụ và tránh xung đột dữ liệu trạng thái.
 * Triển khai: Sử dụng biến static duy nhất, Map lưu User/Auction và synchronized các hàm giao dịch.
 */
public final class AuctionManager {
  private static AuctionManager instance;

  private final Map<String, User> users = new ConcurrentHashMap<>();
  private final Map<String, Auction> auctions = new ConcurrentHashMap<>();

  /**
   * Mục đích: Constructor private ngăn chặn việc khởi tạo trực tiếp từ bên ngoài.
   * Lý do: Đảm bảo nguyên lý của mẫu thiết kế Singleton.
   * Triển khai: Khai báo với phạm vi private.
   */
  private AuctionManager() {}

  /**
   * Mục đích: Lấy instance duy nhất của AuctionManager.
   * Lý do: Cung cấp điểm truy cập toàn cục duy nhất đến dịch vụ quản lý đấu giá.
   * Triển khai: Kiểm tra nếu null thì khởi tạo mới (thread-safe với synchronized).
   */
  public static synchronized AuctionManager getInstance() {
    if (instance == null) {
      instance = new AuctionManager();
    }
    return instance;
  }

  /**
   * Mục đích: Đăng ký một người dùng mới vào hệ thống.
   * Lý do: Quản lý danh sách tài khoản hợp lệ để đăng nhập và phân quyền.
   * Triển khai: Kiểm tra trùng lặp và lưu User vào map users với key là username hoặc id.
   */
  public synchronized void registerUser(User user) {
    if (user == null || user.getUsername() == null) {
      throw new IllegalArgumentException("Thông tin người dùng không hợp lệ");
    }
    users.put(user.getUsername(), user);
  }

  /**
   * Mục đích: Tìm kiếm người dùng theo tên đăng nhập.
   * Lý do: Phục vụ xác thực đăng nhập hoặc kiểm tra thông tin tài khoản.
   * Triển khai: Lấy đối tượng User từ map users bằng key username.
   */
  public User findUserByUsername(String username) {
    return users.get(username);
  }

  /**
   * Mục đích: Tạo mới một phiên đấu giá trên hệ thống.
   * Lý do: Cho phép người bán đưa sản phẩm lên sàn đấu giá.
   * Triển khai: Lưu phiên đấu giá vào map auctions với key là auctionId.
   */
  public synchronized void createAuction(Auction auction) {
    if (auction == null || auction.getId() == null) {
      throw new IllegalArgumentException("Thông tin phiên đấu giá không hợp lệ");
    }
    auctions.put(auction.getId(), auction);
  }

  /**
   * Mục đích: Lấy phiên đấu giá theo mã phiên.
   * Lý do: Truy xuất chi tiết phiên để xem thông tin hoặc đặt giá.
   * Triển khai: Lấy đối tượng Auction từ map auctions bằng key auctionId.
   */
  public Auction getAuction(String auctionId) {
    return auctions.get(auctionId);
  }

  /**
   * Mục đích: Lấy danh sách tất cả các phiên đấu giá đang có trên hệ thống.
   * Lý do: Cung cấp danh sách phiên cho giao diện Client hiển thị.
   * Triển khai: Trả về một List mới chứa các giá trị từ map auctions.
   */
  public List<Auction> getAllAuctions() {
    return new ArrayList<>(auctions.values());
  }

  /**
   * Mục đích: Đặt giá cho một phiên đấu giá bởi một Bidder cụ thể.
   * Lý do: Xử lý giao dịch đấu giá cốt lõi, kiểm tra người dùng và phiên hợp lệ.
   * Triển khai: Tìm auction và bidder, kiểm tra quyền và gọi auction.placeBid(bidder, amount).
   */
  public synchronized void placeBid(String auctionId, String bidderId, double amount)
      throws InvalidBidException, AuctionClosedException, AuthenticationException {
    Auction auction = auctions.get(auctionId);
    if (auction == null) {
      throw new IllegalArgumentException("Không tìm thấy phiên đấu giá: " + auctionId);
    }

    User user = users.values().stream()
        .filter(u -> bidderId.equals(u.getId()) || bidderId.equals(u.getUsername()))
        .findFirst()
        .orElse(null);

    if (!(user instanceof Bidder bidder)) {
      throw new AuthenticationException("Chỉ tài khoản người mua (Bidder) mới có quyền đặt giá");
    }

    auction.placeBid(bidder, amount);
  }

  /**
   * Mục đích: Xóa sạch dữ liệu in-memory (chủ yếu dùng cho unit test).
   * Lý do: Giúp tái tạo trạng thái sạch giữa các ca kiểm thử độc lập.
   * Triển khai: Xóa sạch users map và auctions map.
   */
  public synchronized void reset() {
    users.clear();
    auctions.clear();
  }
}
