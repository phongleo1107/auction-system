package com.team.auction.persistence.dao;

import com.team.auction.model.entity.AutoBid;
import java.util.List;

/**
 * Mục tiêu: Định nghĩa hợp đồng lưu và truy vấn cấu hình đặt giá tự động.
 * Lý do: Hỗ trợ BidManager kích hoạt các AutoBid đang hoạt động của một phiên.
 * Triển khai: Khai báo save, findActiveByAuctionId và deactivate.
 */
public interface AutoBidDao {

  /** Lưu mới hoặc cập nhật cấu hình đặt giá tự động. */
  void save(AutoBid autoBid);

  /** Lấy danh sách cấu hình đặt giá tự động đang hoạt động của phiên. */
  List<AutoBid> findActiveByAuctionId(String auctionId);

  /** Hủy kích hoạt đặt giá tự động của người dùng trong phiên. */
  void deactivate(String auctionId, String bidderId);

  /** Mục tiêu: Tắt toàn bộ Auto-Bid của một người dùng. Lý do: Ngăn tài khoản bị khóa tiếp tục đặt giá tự động. Triển khai: Vô hiệu hóa mọi cấu hình active theo bidderId. */
  void deactivateAllByBidder(String bidderId);
}
