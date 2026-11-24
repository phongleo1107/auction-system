package com.team.auction.service;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.AuctionExisted;
import com.team.auction.exception.AuthenticationException;
import com.team.auction.exception.InvalidBidException;
import com.team.auction.exception.UserExisted;
import com.team.auction.exception.UserNotFoundException;
import com.team.auction.model.Auction;
import com.team.auction.model.Bidder;
import com.team.auction.model.User;

/**
 * Mục đích: Singleton quản lý toàn bộ dữ liệu người dùng và các phiên đấu giá trong bộ nhớ server.
 * Lý do: Đảm bảo duy nhất một điểm điều phối nghiệp vụ và tránh xung đột dữ liệu trạng thái.
 * Triển khai: Sử dụng biến static duy nhất, Map lưu User/Auction và synchronized các hàm giao dịch.
 */
public final class AuctionManager {

    private static AuctionManager instance;
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, Auction> auctions = new ConcurrentHashMap<>(); // auction_id: auction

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
    if (instance == null){
      instance = new AuctionManager();
    }
    return instance;
  }

  /**
   * Mục đích: Đăng ký một người dùng mới vào hệ thống.
   * Lý do: Quản lý danh sách tài khoản hợp lệ để đăng nhập và phân quyền.
   * Triển khai: Kiểm tra trùng lặp và lưu User vào map users với key là username.
   */

  public synchronized void registerUser(User user) throws UserExisted {
    if (user == null
        || user.getUsername() == null
        || user.getId() == null) {
      throw new IllegalArgumentException("Người dùng, username và id không được để trống.");
    }
    if (findUserByUsername(user.getUsername()).isPresent()) {
      throw new UserExisted("Tên đăng nhập đã được sử dụng trước đó.");
    }
    if (findUserById(user.getId()).isPresent()) {
      throw new UserExisted("Mã ID người dùng đã được sử dụng trước đó.");
    }
    usersByUsername.put(user.getUsername(), user);
  }

  /**
   * Mục đích: Tìm kiếm người dùng theo tên đăng nhập mà không trả về ngoại lệ.
   * Lý do: Phục vụ xác thực đăng nhập hoặc kiểm tra thông tin tài khoản.
   * Triển khai: Trả về đúng đối tượng User đang được lưu trong map users.
   */
  
  public Optional<User> findUserByUsername(String username){
    if (username == null) {
      return Optional.empty();
    }
    return Optional.ofNullable(usersByUsername.get(username));
  }

  /**
   * Mục đích: Tìm kiếm người dùng theo mã định danh.
   * Lý do: Phân biệt ID của entity với username dùng để đăng nhập.
   * Triển khai: Duyệt danh sách User theo username vì bidderId là định danh phụ.
   */
  public Optional<User> findUserById(String id) {
    if (id == null) {
      return Optional.empty();
    }
    for (User user : usersByUsername.values()) {
      if (id.equals(user.getId())) {
        return Optional.of(user);
      }
    }
    return Optional.empty();
  }

  /**
   * Mục đích: Tạo mới một phiên đấu giá trên hệ thống.
   * Lý do: Cho phép người bán đưa sản phẩm lên sàn đấu giá.
   * Triển khai: Lưu phiên đấu giá vào map auctions với key là auctionId.
   */

  public synchronized void createAuction(Auction auction) {
    if (auction == null || auction.getId() == null) {
        throw new IllegalArgumentException("Phiên đấu giá và mã ID của nó không được để trống.");
    }
    if (auctions.putIfAbsent(auction.getId(), auction) != null) {
        throw new AuctionExisted("Phiên đấu giá đã tồn tại.");
    }
}

  /**
   * Mục đích: Lấy phiên đấu giá theo mã phiên.
   * Lý do: Truy xuất chi tiết phiên để xem thông tin hoặc đặt giá.
   * Triển khai: Trả về đúng đối tượng Auction đang được lưu trong map auctions.
   */
  public Optional<Auction> getAuction(String auctionId) {
    if (auctionId == null) {
        return Optional.empty();
    }
    return Optional.ofNullable(auctions.get(auctionId));
  }

  /**
   * Mục đích: Lấy danh sách tất cả các phiên đấu giá đang có trên hệ thống.
   * Lý do: Cung cấp danh sách phiên cho giao diện Client hiển thị.
   * Triển khai: Trả về một List mới chứa các giá trị từ map auctions.
   */

  public List<Auction> getAllAuctions() {
    List<Auction> auction_list = new ArrayList<>();
    for (Auction auction: auctions.values()){
      auction_list.add(auction);
    }
    return auction_list;
  }

  /**
   * Mục đích: Đặt giá cho một phiên đấu giá bởi một Bidder cụ thể.
   * Lý do: Xử lý giao dịch đấu giá cốt lõi, kiểm tra người dùng và phiên hợp lệ.
   * Triển khai: Tìm auction và bidder, kiểm tra quyền và gọi auction.placeBid(bidder, amount).
   */

  public synchronized void placeBid(String auctionId, String bidderUsername, double amount)
    throws InvalidBidException, AuctionClosedException, AuthenticationException, UserNotFoundException {

    Auction auction = getAuction(auctionId)
        .orElseThrow(() -> new IllegalArgumentException("Phiên đấu giá không tồn tại."));

    User user = findUserByUsername(bidderUsername)
        .orElseThrow(() -> new UserNotFoundException(
            "Không tìm thấy người dùng: " + bidderUsername));

    placeBid(auction, user, amount);
  }

  /**
   * Mục đích: Cho phép đặt giá khi caller đã có mã định danh bidder thay vì username.
   * Lý do: Giữ riêng hai loại định danh để không đoán mơ hồ chuỗi đầu vào.
   * Triển khai: Tìm User theo id, sau đó dùng chung quy trình xác thực và đặt giá.
   */
  public synchronized void placeBidByBidderId(String auctionId, String bidderId, double amount)
      throws InvalidBidException, AuctionClosedException, AuthenticationException, UserNotFoundException {

    Auction auction = getAuction(auctionId)
        .orElseThrow(() -> new IllegalArgumentException("Phiên đấu giá không tồn tại."));

    User user = findUserById(bidderId)
        .orElseThrow(() -> new UserNotFoundException(
            "Không tìm thấy người dùng: " + bidderId));

    placeBid(auction, user, amount);
  }

  private void placeBid(Auction auction, User user, double amount)
      throws InvalidBidException, AuctionClosedException, AuthenticationException {
    if (!(user instanceof Bidder)) {
      throw new AuthenticationException("Người đấu giá không có quyền đặt giá.");
    }

    auction.placeBid((Bidder) user, amount);
}

  /**
   * Mục đích: Xóa sạch dữ liệu in-memory (chủ yếu dùng cho unit test).
   * Lý do: Giúp tái tạo trạng thái sạch giữa các ca kiểm thử độc lập.
   * Triển khai: Xóa sạch users map và auctions map.
   */
  public synchronized void reset() {
    usersByUsername.clear();
    auctions.clear();
  } 
}
