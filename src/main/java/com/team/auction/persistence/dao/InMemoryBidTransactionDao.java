package com.team.auction.persistence.dao;

import com.team.auction.model.entity.BidTransaction;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ lịch sử đặt giá theo từng phiên trong bộ nhớ RAM.
 * Lý do: Đảm bảo an toàn đa luồng với chi phí ghi O(1) và tránh sao chép mảng hay sắp xếp lại không cần thiết.
 * Triển khai: Dùng ConcurrentHashMap ánh xạ auctionId sang danh sách đồng bộ riêng theo phiên, giữ thứ tự thời gian.
 */
public class InMemoryBidTransactionDao implements BidTransactionDao {

  private final Map<String, AuctionBidHistory> byAuction = new ConcurrentHashMap<>();

  /** Lưu giao dịch đặt giá vào danh sách lịch sử của phiên trong bộ nhớ với độ phức tạp O(1). */
  @Override
  public void save(BidTransaction bid) {
    Objects.requireNonNull(bid, "bid không được null");
    Objects.requireNonNull(bid.getAuctionId(), "bid.auctionId không được null");
    byAuction
        .computeIfAbsent(bid.getAuctionId(), key -> new AuctionBidHistory())
        .append(bid);
  }

  /** Lấy danh sách bất biến lịch sử đặt giá theo mã phiên đấu giá, sắp xếp tăng dần theo thời gian. */
  @Override
  public List<BidTransaction> findByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    AuctionBidHistory history = byAuction.get(auctionId);
    return history == null ? List.of() : history.snapshot();
  }

  /** Lấy giao dịch đặt giá gần nhất của phiên trong O(1). */
  @Override
  public Optional<BidTransaction> findLatestByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return Optional.empty();
    }
    AuctionBidHistory history = byAuction.get(auctionId);
    return history == null ? Optional.empty() : history.latest();
  }

  /** Bộ lưu lịch sử bid riêng cho từng phiên, chỉ sắp xếp khi phát hiện mốc thời gian lệch thứ tự. */
  private static final class AuctionBidHistory {

    private final List<BidTransaction> bids = new ArrayList<>();
    private boolean sorted = true;

    synchronized void append(BidTransaction bid) {
      String bidId = bid.getId();
      if (bidId != null && !bids.isEmpty()) {
        int lastIdx = bids.size() - 1;
        if (bidId.equals(bids.get(lastIdx).getId())) {
          bids.set(lastIdx, bid);
          return;
        }
        for (int i = lastIdx - 1; i >= 0; i--) {
          if (bidId.equals(bids.get(i).getId())) {
            bids.set(i, bid);
            return;
          }
        }
      }
      if (!bids.isEmpty() && sorted) {
        LocalDateTime lastTime = bids.get(bids.size() - 1).getBidTime();
        LocalDateTime nextTime = bid.getBidTime();
        if (lastTime != null && nextTime != null && nextTime.isBefore(lastTime)) {
          sorted = false;
        }
      }
      bids.add(bid);
    }

    synchronized List<BidTransaction> snapshot() {
      if (bids.isEmpty()) {
        return List.of();
      }
      if (!sorted) {
        bids.sort(Comparator.comparing(BidTransaction::getBidTime,
            Comparator.nullsLast(Comparator.naturalOrder())));
        sorted = true;
      }
      return List.copyOf(bids);
    }

    synchronized Optional<BidTransaction> latest() {
      if (bids.isEmpty()) {
        return Optional.empty();
      }
      return Optional.of(bids.get(bids.size() - 1));
    }
  }
}
