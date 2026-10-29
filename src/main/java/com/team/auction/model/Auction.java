package com.team.auction.model;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.InvalidBidException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Mục đích: Đại diện cho một phiên đấu giá hoàn chỉnh.
 * Lý do: Quản lý sản phẩm, người bán, giá hiện tại, người dẫn đầu và lịch sử đặt giá.
 * Triển khai: Kế thừa Entity, liên kết với Item, Seller, Bidder và List&lt;BidTransaction&gt;.
 */
public class Auction extends Entity {
  private static final long serialVersionUID = 1L;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính (attributes) theo thiết kế PRD
  // Gợi ý:
  // - item: Item (Món hàng đem ra đấu giá)
  // - seller: Seller (Người bán sở hữu món hàng)
  // - currentPrice: double (Mức giá hiện tại cao nhất)
  // - currentWinner: Bidder (Người đang trả giá cao nhất)
  // - endTime: LocalDateTime (Thời hạn kết thúc phiên đấu giá)
  // - status: AuctionStatus (Trạng thái phiên, khởi tạo mặc định là AuctionStatus.OPEN)
  // - bidHistory: List<BidTransaction> (Lịch sử các lượt đặt giá, khởi tạo rỗng)
  // =========================================================================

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
    // TODO: Sinh viên gọi super(id, createdAt), gán item, seller, endTime,
    //       gán currentPrice = startingPrice của item, và status = AuctionStatus.OPEN
  }

  /**
   * Mục đích: Thực hiện đặt giá vào phiên đấu giá (an toàn đồng thời).
   * Lý do: Kiểm tra tính hợp lệ về trạng thái phiên, mức giá và ghi nhận người dẫn đầu mới.
   * Triển khai: Ném ngoại lệ nếu phiên không RUNNING hoặc giá <= currentPrice; ngược lại cập nhật giá và lịch sử.
   */
  public synchronized void placeBid(Bidder bidder, double amount)
      throws InvalidBidException, AuctionClosedException {
    // TODO: Sinh viên tự cài đặt kiểm tra:
    // 1. Kiểm tra status: nếu khác RUNNING -> throw new AuctionClosedException(...)
    // 2. Kiểm tra amount: nếu <= currentPrice -> throw new InvalidBidException(...)
    // 3. Cập nhật currentPrice = amount, currentWinner = bidder
    // 4. Tạo đối tượng BidTransaction mới và thêm vào danh sách bidHistory
    throw new UnsupportedOperationException("TODO: Cài đặt logic placeBid()");
  }

  /**
   * Mục đích: Lấy sản phẩm đang được đấu giá.
   * Lý do: Cung cấp thông tin sản phẩm cho người xem.
   * Triển khai: Trả về trường item.
   */
  public Item getItem() {
    // TODO: Sinh viên trả về trường item sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getItem()");
  }

  /**
   * Mục đích: Gán sản phẩm cho phiên.
   * Lý do: Thiết lập món hàng khi tạo phiên.
   * Triển khai: Gán giá trị vào trường item.
   */
  public void setItem(Item item) {
    // TODO: Sinh viên gán giá trị cho trường item sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setItem()");
  }

  /**
   * Mục đích: Lấy thông tin người bán.
   * Lý do: Xác định chủ sở hữu món hàng.
   * Triển khai: Trả về trường seller.
   */
  public Seller getSeller() {
    // TODO: Sinh viên trả về trường seller sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getSeller()");
  }

  /**
   * Mục đích: Gán người bán cho phiên.
   * Lý do: Liên kết tài khoản người đăng bán.
   * Triển khai: Gán giá trị vào trường seller.
   */
  public void setSeller(Seller seller) {
    // TODO: Sinh viên gán giá trị cho trường seller sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setSeller()");
  }

  /**
   * Mục đích: Lấy mức giá hiện tại của phiên.
   * Lý do: Hiển thị giá cao nhất hiện tại cho các bidder theo dõi.
   * Triển khai: Trả về trường currentPrice.
   */
  public double getCurrentPrice() {
    // TODO: Sinh viên trả về trường currentPrice sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getCurrentPrice()");
  }

  /**
   * Mục đích: Gán mức giá hiện tại.
   * Lý do: Cập nhật giá khi có người trả giá cao hơn.
   * Triển khai: Gán giá trị vào trường currentPrice.
   */
  public void setCurrentPrice(double currentPrice) {
    // TODO: Sinh viên gán giá trị cho trường currentPrice sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setCurrentPrice()");
  }

  /**
   * Mục đích: Lấy thông tin người đang trả giá cao nhất.
   * Lý do: Biết được ai đang dẫn đầu phiên đấu giá.
   * Triển khai: Trả về trường currentWinner.
   */
  public Bidder getCurrentWinner() {
    // TODO: Sinh viên trả về trường currentWinner sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getCurrentWinner()");
  }

  /**
   * Mục đích: Gán người đang dẫn đầu phiên.
   * Lý do: Cập nhật người thắng tạm thời.
   * Triển khai: Gán giá trị vào trường currentWinner.
   */
  public void setCurrentWinner(Bidder currentWinner) {
    // TODO: Sinh viên gán giá trị cho trường currentWinner sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setCurrentWinner()");
  }

  /**
   * Mục đích: Lấy thời gian kết thúc phiên đấu giá.
   * Lý do: Đếm ngược thời gian hoặc kiểm tra tự động đóng phiên.
   * Triển khai: Trả về trường endTime.
   */
  public LocalDateTime getEndTime() {
    // TODO: Sinh viên trả về trường endTime sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getEndTime()");
  }

  /**
   * Mục đích: Gán thời gian kết thúc phiên.
   * Lý do: Thiết lập hạn chót đấu giá.
   * Triển khai: Gán giá trị vào trường endTime.
   */
  public void setEndTime(LocalDateTime endTime) {
    // TODO: Sinh viên gán giá trị cho trường endTime sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setEndTime()");
  }

  /**
   * Mục đích: Lấy trạng thái hiện tại của phiên.
   * Lý do: Kiểm tra phiên OPEN, RUNNING hay FINISHED.
   * Triển khai: Trả về trường status.
   */
  public AuctionStatus getStatus() {
    // TODO: Sinh viên trả về trường status sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getStatus()");
  }

  /**
   * Mục đích: Cập nhật trạng thái của phiên.
   * Lý do: Chuyển vòng đời phiên đấu giá khi bắt đầu hoặc hết giờ.
   * Triển khai: Gán giá trị vào trường status.
   */
  public void setStatus(AuctionStatus status) {
    // TODO: Sinh viên gán giá trị cho trường status sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setStatus()");
  }

  /**
   * Mục đích: Lấy toàn bộ lịch sử các lượt đặt giá trong phiên.
   * Lý do: Hiển thị biểu đồ/bảng lịch sử bước giá cho người dùng.
   * Triển khai: Trả về trường bidHistory.
   */
  public List<BidTransaction> getBidHistory() {
    // TODO: Sinh viên trả về trường bidHistory sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getBidHistory()");
  }

  /**
   * Mục đích: Gán danh sách lịch sử đặt giá.
   * Lý do: Nạp lại lịch sử từ tệp lưu trữ.
   * Triển khai: Gán giá trị vào trường bidHistory.
   */
  public void setBidHistory(List<BidTransaction> bidHistory) {
    // TODO: Sinh viên gán giá trị cho trường bidHistory sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setBidHistory()");
  }
}
