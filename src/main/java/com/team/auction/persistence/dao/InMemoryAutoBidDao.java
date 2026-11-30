package com.team.auction.persistence.dao;

import com.team.auction.model.entity.AutoBid;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mục tiêu: Cài đặt lưu trữ AutoBid theo phiên đấu giá trong bộ nhớ RAM.
 * Lý do: Cho phép BidManager tra cứu và cập nhật nhanh cấu hình AutoBid.
 * Triển khai: TODO hoàn thiện save, findActiveByAuctionId và deactivate.
 */
public class InMemoryAutoBidDao implements AutoBidDao {

  private final Map<String, CopyOnWriteArrayList<AutoBid>> byAuction = new ConcurrentHashMap<>();

  /** Lưu cấu hình đặt giá tự động vào bộ nhớ theo phiên đấu giá. */
  @Override
  public void save(AutoBid autoBid) {
    throw new UnsupportedOperationException("TODO: Lưu AutoBid vào InMemoryAutoBidDao");
  }

  /** Lấy danh sách các AutoBid đang hoạt động của một phiên đấu giá. */
  @Override
  public List<AutoBid> findActiveByAuctionId(String auctionId) {
    throw new UnsupportedOperationException("TODO: Lấy danh sách AutoBid đang hoạt động");
  }

  /** Hủy kích hoạt AutoBid của người đặt giá trong phiên chỉ định. */
  @Override
  public void deactivate(String auctionId, String bidderId) {
    throw new UnsupportedOperationException("TODO: Hủy kích hoạt AutoBid");
  }
}
