package com.team.auction.persistence.dao;

import com.team.auction.model.entity.BidTransaction;
import java.util.List;

/**
 * Mục tiêu: Định nghĩa hợp đồng lưu và truy vấn lịch sử đặt giá.
 * Lý do: Cung cấp dữ liệu lịch sử cho phòng đấu giá và biểu đồ biến động giá.
 * Triển khai: Khai báo save và findByAuctionId.
 */
public interface BidTransactionDao {

  void save(BidTransaction bid);

  List<BidTransaction> findByAuctionId(String auctionId);
}
