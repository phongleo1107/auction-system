package com.team.auction.persistence.dao;

import com.team.auction.model.entity.AutoBid;
import java.util.List;

/**
 * Mục tiêu: Định nghĩa hợp đồng lưu và truy vấn cấu hình đặt giá tự động.
 * Lý do: Hỗ trợ BidManager kích hoạt các AutoBid đang hoạt động của một phiên.
 * Triển khai: Khai báo save, findActiveByAuctionId và deactivate.
 */
public interface AutoBidDao {

  void save(AutoBid autoBid);

  List<AutoBid> findActiveByAuctionId(String auctionId);

  void deactivate(String auctionId, String bidderId);
}
