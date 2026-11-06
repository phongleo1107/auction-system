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
import com.team.auction.model.Auction;
import com.team.auction.model.Bidder;
import com.team.auction.model.User;

/**
 * Mục đích: Singleton quản lý toàn bộ dữ liệu người dùng và các phiên đấu giá trong bộ nhớ server.
 * Lý do: Đảm bảo duy nhất một điểm điều phối nghiệp vụ và tránh xung đột dữ liệu trạng thái.
 * Triển khai: Sử dụng biến static duy nhất, Map lưu User/Auction và synchronized các hàm giao dịch.
 */
public final class AuctionManager {

    private static final AuctionManager instance = null; // every AuctionManager should have only 1 instance 
    private final Map<String, User> users = new ConcurrentHashMap<>(); // username: full_name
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
      AuctionManager instance = new AuctionManager();
    }
    return instance;
  }

  /**
   * Mục đích: Đăng ký một người dùng mới vào hệ thống.
   * Lý do: Quản lý danh sách tài khoản hợp lệ để đăng nhập và phân quyền.
   * Triển khai: Kiểm tra trùng lặp và lưu User vào map users với key là username.
   */

  public synchronized void registerUser(User user) throws UserExisted{
    if (findUserByUsername(user.getUsername()).isPresent()){
      users.put(user.getId(), user);
    }else{
      throw new UserExisted("Tên đã được sử dụng trước đó. Vui lòng tạo tên khác.");
    }
  }

  /**
   * Mục đích: Tìm kiếm người dùng theo tên đăng nhập mà không trả về ngoại lệ.
   * Lý do: Phục vụ xác thực đăng nhập hoặc kiểm tra thông tin tài khoản.
   * Triển khai: Lấy đối tượng User từ map users bằng key username.
   */
  
  public Optional<User> findUserByUsername(String username){
    return Optional.ofNullable(users.get(username)); // return null if doesn't exist, else return User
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
   * Triển khai: Lấy đối tượng Auction từ map auctions bằng key auctionId.
   */
  public Optional<Auction> getAuction(String auctionId) {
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

  public synchronized void placeBid(String auctionId, String bidderId, double amount)
      throws InvalidBidException, AuctionClosedException, AuthenticationException {
    
    // TODO: Sinh viên tự cài đặt điều phối đặt giá:
    // 1. Tìm Auction theo auctionId, ném IllegalArgumentException nếu không tìm thấy
    // 2. Tìm User theo bidderId, kiểm tra nếu không phải instance của Bidder -> ném AuthenticationException
    // 3. Gọi auction.placeBid(bidder, amount) để ghi nhận đặt giá
    
    boolean auction_exists = false;
    boolean amount_valid = false;

    if (getAuction(auctionId).isPresent()){
      auction_exists = true;
    }else{
      throw new IllegalArgumentException("Phiên đấu giá không tồn tại.");
    }

    Auction auction = auctions.get(auctionId);

    if (amount > auction.getCurrentPrice()){
      amount_valid = true;
    }else{
      throw new InvalidBidException("Số tiền đấu giá phải cao hơn mức hiện tại.");
    }

    if (findUserByUsername(bidderId).isPresent()){
      User user = users.get(bidderId);
      if (user instanceof Bidder){
        Bidder bidder = (Bidder) user;
        if (auction_exists && amount_valid){
          auction.placeBid(bidder, amount);
        }
      }
    }else{
      throw new AuthenticationException("Người đấu giá không tồn tại.");
    }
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
