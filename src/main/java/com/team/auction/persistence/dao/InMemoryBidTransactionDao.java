package com.team.auction.persistence.dao;

import com.team.auction.model.entity.BidTransaction;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mục tiêu: Cài đặt lưu trữ lịch sử đặt giá theo từng phiên trong bộ nhớ RAM.
 * Lý do: Đảm bảo an toàn khi đọc biểu đồ giá và ghi lượt bid mới đồng thời.
 * Triển khai: Dùng ConcurrentHashMap và CopyOnWriteArrayList gom theo auctionId, trả về bản sao sắp xếp theo bidTime.
 */
public class InMemoryBidTransactionDao implements BidTransactionDao {

  private final Map<String, CopyOnWriteArrayList<BidTransaction>> byAuction =
      new ConcurrentHashMap<>();

  /** Lưu giao dịch đặt giá vào danh sách lịch sử của phiên trong bộ nhớ. */
  @Override
  public void save(BidTransaction bid) {
    Objects.requireNonNull(bid, "bid không được null");
    Objects.requireNonNull(bid.getAuctionId(), "bid.auctionId không được null");
    byAuction
        .computeIfAbsent(bid.getAuctionId(), key -> new CopyOnWriteArrayList<>())
        .add(bid);
  }

  /** Lấy danh sách lịch sử đặt giá theo mã phiên đấu giá, sắp xếp tăng dần theo thời gian. */
  @Override
  public List<BidTransaction> findByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    List<BidTransaction> list = byAuction.get(auctionId);
    if (list == null || list.isEmpty()) {
      return List.of();
    }
    return list.stream()
        .sorted(Comparator.comparing(BidTransaction::getBidTime))
        .toList();
  }
}
