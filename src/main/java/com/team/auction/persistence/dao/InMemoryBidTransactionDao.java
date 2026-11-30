package com.team.auction.persistence.dao;

import com.team.auction.model.entity.BidTransaction;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mục tiêu: Cài đặt lưu trữ lịch sử đặt giá theo từng phiên trong bộ nhớ RAM.
 * Lý do: Đảm bảo an toàn khi đọc biểu đồ giá và ghi lượt bid mới đồng thời.
 * Triển khai: TODO dùng ConcurrentHashMap và CopyOnWriteArrayList để lưu lịch sử theo auctionId.
 */
public class InMemoryBidTransactionDao implements BidTransactionDao {

  private final Map<String, CopyOnWriteArrayList<BidTransaction>> byAuction =
      new ConcurrentHashMap<>();

  /** Lưu giao dịch đặt giá vào danh sách lịch sử của phiên trong bộ nhớ. */
  @Override
  public void save(BidTransaction bid) {
    throw new UnsupportedOperationException("TODO: Lưu BidTransaction vào InMemoryBidTransactionDao");
  }

  /** Lấy danh sách lịch sử đặt giá theo mã phiên đấu giá. */
  @Override
  public List<BidTransaction> findByAuctionId(String auctionId) {
    throw new UnsupportedOperationException("TODO: Lấy lịch sử BidTransaction theo auctionId");
  }
}
