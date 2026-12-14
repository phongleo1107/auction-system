package com.team.auction.persistence.dao;

import com.team.auction.model.entity.BidTransaction;
import java.util.List;
import java.util.Optional;

/**
 * Mục tiêu: Định nghĩa hợp đồng lưu và truy vấn lịch sử đặt giá.
 * Lý do: Cung cấp dữ liệu lịch sử cho phòng đấu giá và biểu đồ biến động giá.
 * Triển khai: Khai báo save, findByAuctionId và findLatestByAuctionId.
 */
public interface BidTransactionDao {

  /** Lưu một giao dịch đặt giá vào lịch sử. */
  void save(BidTransaction bid);

  /** Lấy danh sách lịch sử đặt giá của một phiên đấu giá. */
  List<BidTransaction> findByAuctionId(String auctionId);

  /** Lấy giao dịch đặt giá gần nhất của một phiên đấu giá để tránh quét toàn bộ lịch sử. */
  default Optional<BidTransaction> findLatestByAuctionId(String auctionId) {
    List<BidTransaction> bids = findByAuctionId(auctionId);
    return bids.isEmpty() ? Optional.empty() : Optional.of(bids.get(bids.size() - 1));
  }
}
