package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Auction;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ phiên đấu giá trong bộ nhớ RAM bằng ConcurrentHashMap.
 * Lý do: Cho phép truy xuất phiên đấu giá an toàn luồng với độ trễ thấp.
 * Triển khai: Lưu theo auctionId trong ConcurrentHashMap và lọc danh sách bất biến theo sellerId.
 */
public class InMemoryAuctionDao implements AuctionDao {

  private final Map<String, Auction> storage = new ConcurrentHashMap<>();

  /** Lưu mới hoặc cập nhật phiên đấu giá vào bộ nhớ. */
  @Override
  public void save(Auction auction) {
    Objects.requireNonNull(auction, "auction không được null");
    Objects.requireNonNull(auction.getId(), "auction.id không được null");
    storage.put(auction.getId(), auction);
  }

  /** Tìm phiên đấu giá trong bộ nhớ theo mã định danh. */
  @Override
  public Optional<Auction> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  /** Lọc danh sách phiên đấu giá theo mã người bán. */
  @Override
  public List<Auction> findBySellerId(String sellerId) {
    if (sellerId == null || sellerId.isBlank()) {
      return List.of();
    }
    return storage.values().stream()
        .filter(auction -> sellerId.equals(auction.getSellerId()))
        .toList();
  }

  /** Trả về bản sao danh sách toàn bộ phiên đấu giá đang lưu. */
  @Override
  public List<Auction> findAll() {
    return List.copyOf(storage.values());
  }

  /** Đếm số lượng phiên đấu giá hiện có trong bộ nhớ. */
  @Override
  public int count() {
    return storage.size();
  }
}
