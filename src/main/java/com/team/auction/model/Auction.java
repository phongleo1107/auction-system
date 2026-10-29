package com.team.auction.model;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.InvalidBidException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Mục đích: Đại diện cho một phiên đấu giá hoàn chỉnh.
 * Lý do: Quản lý sản phẩm, người bán, giá hiện tại, người dẫn đầu và lịch sử đặt giá.
 * Triển khai: Kế thừa Entity, liên kết với Item, Seller, Bidder và List&lt;BidTransaction&gt;.
 */
public class Auction extends Entity {
  private static final long serialVersionUID = 1L;

  private Item item;
  private Seller seller;
  private double currentPrice;
  private Bidder currentWinner;
  private LocalDateTime endTime;
  private AuctionStatus status = AuctionStatus.OPEN;
  private List<BidTransaction> bidHistory = new ArrayList<>();

  /**
   * Mục đích: Khởi tạo phiên đấu giá rỗng.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gọi super().
   */
  public Auction() {
    super();
  }

  /**
   * Mục đích: Khởi tạo phiên đấu giá với thông tin ban đầu.
   * Lý do: Cho phép Seller tạo phiên mới với sản phẩm và thời hạn kết thúc.
   * Triển khai: Gọi super(id, now), gán item, seller, endTime, gán currentPrice = startingPrice.
   */
  public Auction(String id, Item item, Seller seller, LocalDateTime endTime) {
    super(id, LocalDateTime.now());
    this.item = item;
    this.seller = seller;
    this.endTime = endTime;
    this.currentPrice = item != null ? item.getStartingPrice() : 0.0;
    this.status = AuctionStatus.OPEN;
  }

  /**
   * Mục đích: Thực hiện đặt giá vào phiên đấu giá.
   * Lý do: Kiểm tra tính hợp lệ về trạng thái phiên, mức giá và ghi nhận người dẫn đầu mới.
   * Triển khai: Ném ngoại lệ nếu phiên không RUNNING hoặc giá &lt;= currentPrice; ngược lại cập nhật giá và lịch sử.
   */
  public synchronized void placeBid(Bidder bidder, double amount)
      throws InvalidBidException, AuctionClosedException {
    if (this.status != AuctionStatus.RUNNING) {
      throw new AuctionClosedException("Phiên đấu giá hiện không mở để đặt giá: " + this.status);
    }
    if (amount <= this.currentPrice) {
      throw new InvalidBidException("Giá đặt (" + amount + ") phải lớn hơn giá hiện tại (" + this.currentPrice + ")");
    }
    this.currentPrice = amount;
    this.currentWinner = bidder;
    String txId = "tx-" + System.currentTimeMillis();
    BidTransaction tx = new BidTransaction(txId, this.id, bidder.getId(), amount, LocalDateTime.now());
    this.bidHistory.add(tx);
  }

  /**
   * Mục đích: Lấy sản phẩm đang được đấu giá.
   * Lý do: Cung cấp thông tin sản phẩm cho người xem.
   * Triển khai: Trả về trường item.
   */
  public Item getItem() {
    return item;
  }

  /**
   * Mục đích: Gán sản phẩm cho phiên.
   * Lý do: Thiết lập món hàng khi tạo phiên.
   * Triển khai: Gán giá trị vào trường item.
   */
  public void setItem(Item item) {
    this.item = item;
  }

  /**
   * Mục đích: Lấy thông tin người bán.
   * Lý do: Xác định chủ sở hữu món hàng.
   * Triển khai: Trả về trường seller.
   */
  public Seller getSeller() {
    return seller;
  }

  /**
   * Mục đích: Gán người bán cho phiên.
   * Lý do: Liên kết tài khoản người đăng bán.
   * Triển khai: Gán giá trị vào trường seller.
   */
  public void setSeller(Seller seller) {
    this.seller = seller;
  }

  /**
   * Mục đích: Lấy mức giá hiện tại của phiên.
   * Lý do: Hiển thị giá cao nhất hiện tại cho các bidder theo dõi.
   * Triển khai: Trả về trường currentPrice.
   */
  public double getCurrentPrice() {
    return currentPrice;
  }

  /**
   * Mục đích: Gán mức giá hiện tại.
   * Lý do: Cập nhật giá khi có người trả giá cao hơn.
   * Triển khai: Gán giá trị vào trường currentPrice.
   */
  public void setCurrentPrice(double currentPrice) {
    this.currentPrice = currentPrice;
  }

  /**
   * Mục đích: Lấy thông tin người đang trả giá cao nhất.
   * Lý do: Biết được ai đang dẫn đầu phiên đấu giá.
   * Triển khai: Trả về trường currentWinner.
   */
  public Bidder getCurrentWinner() {
    return currentWinner;
  }

  /**
   * Mục đích: Gán người đang dẫn đầu phiên.
   * Lý do: Cập nhật người thắng tạm thời.
   * Triển khai: Gán giá trị vào trường currentWinner.
   */
  public void setCurrentWinner(Bidder currentWinner) {
    this.currentWinner = currentWinner;
  }

  /**
   * Mục đích: Lấy thời gian kết thúc phiên đấu giá.
   * Lý do: Đếm ngược thời gian hoặc kiểm tra tự động đóng phiên.
   * Triển khai: Trả về trường endTime.
   */
  public LocalDateTime getEndTime() {
    return endTime;
  }

  /**
   * Mục đích: Gán thời gian kết thúc phiên.
   * Lý do: Thiết lập hạn chót đấu giá.
   * Triển khai: Gán giá trị vào trường endTime.
   */
  public void setEndTime(LocalDateTime endTime) {
    this.endTime = endTime;
  }

  /**
   * Mục đích: Lấy trạng thái hiện tại của phiên.
   * Lý do: Kiểm tra phiên OPEN, RUNNING hay FINISHED.
   * Triển khai: Trả về trường status.
   */
  public AuctionStatus getStatus() {
    return status;
  }

  /**
   * Mục đích: Cập nhật trạng thái của phiên.
   * Lý do: Chuyển vòng đời phiên đấu giá khi bắt đầu hoặc hết giờ.
   * Triển khai: Gán giá trị vào trường status.
   */
  public void setStatus(AuctionStatus status) {
    this.status = status;
  }

  /**
   * Mục đích: Lấy toàn bộ lịch sử các lượt đặt giá trong phiên.
   * Lý do: Hiển thị biểu đồ/bảng lịch sử bước giá cho người dùng.
   * Triển khai: Trả về trường bidHistory.
   */
  public List<BidTransaction> getBidHistory() {
    return bidHistory;
  }

  /**
   * Mục đích: Gán danh sách lịch sử đặt giá.
   * Lý do: Nạp lại lịch sử từ tệp lưu trữ.
   * Triển khai: Gán giá trị vào trường bidHistory.
   */
  public void setBidHistory(List<BidTransaction> bidHistory) {
    this.bidHistory = bidHistory;
  }
}
