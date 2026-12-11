package com.team.auction.persistence.dao;

import com.team.auction.model.entity.AutoBid;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mục tiêu: Cài đặt lưu trữ AutoBid theo phiên đấu giá trong bộ nhớ RAM.
 * Lý do: Cho phép BidManager tra cứu và cập nhật nhanh cấu hình AutoBid.
 * Triển khai: Upsert nguyên tử theo cặp (auctionId, bidderId) bằng ConcurrentHashMap.compute().
 */
public class InMemoryAutoBidDao implements AutoBidDao {

  private final Map<String, CopyOnWriteArrayList<AutoBid>> byAuction = new ConcurrentHashMap<>();

  /** Lưu hoặc ghi đè cấu hình đặt giá tự động của người dùng trong phiên đấu giá. */
  @Override
  public void save(AutoBid autoBid) {
    Objects.requireNonNull(autoBid, "autoBid không được null");
    Objects.requireNonNull(autoBid.getAuctionId(), "autoBid.auctionId không được null");
    Objects.requireNonNull(autoBid.getBidderId(), "autoBid.bidderId không được null");

    byAuction.compute(autoBid.getAuctionId(), (key, list) -> {
      CopyOnWriteArrayList<AutoBid> target = (list != null) ? list : new CopyOnWriteArrayList<>();
      target.removeIf(existing -> autoBid.getBidderId().equals(existing.getBidderId()));
      target.add(autoBid);
      return target;
    });
  }

  /** Lấy danh sách các AutoBid đang hoạt động của một phiên đấu giá. */
  @Override
  public List<AutoBid> findActiveByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    List<AutoBid> list = byAuction.get(auctionId);
    if (list == null || list.isEmpty()) {
      return List.of();
    }
    return list.stream()
        .filter(AutoBid::isActive)
        .toList();
  }

  /** Hủy kích hoạt AutoBid của người đặt giá trong phiên chỉ định. */
  @Override
  public void deactivate(String auctionId, String bidderId) {
    if (auctionId == null || auctionId.isBlank() || bidderId == null || bidderId.isBlank()) {
      return;
    }
    List<AutoBid> list = byAuction.get(auctionId);
    if (list == null) {
      return;
    }
    for (AutoBid autoBid : list) {
      if (bidderId.equals(autoBid.getBidderId())) {
        autoBid.setActive(false);
      }
    }
  }

  /** Mục tiêu: Tắt toàn bộ Auto-Bid của một người dùng. Lý do: Ngăn tài khoản bị khóa tiếp tục đặt giá tự động. Triển khai: Duyệt các danh sách an toàn luồng và vô hiệu hóa cấu hình khớp bidderId. */
  @Override
  public void deactivateAllByBidder(String bidderId) {
    if (bidderId == null || bidderId.isBlank()) {
      return;
    }
    for (List<AutoBid> list : byAuction.values()) {
      for (AutoBid autoBid : list) {
        if (bidderId.equals(autoBid.getBidderId())) {
          autoBid.setActive(false);
        }
      }
    }
  }
}
