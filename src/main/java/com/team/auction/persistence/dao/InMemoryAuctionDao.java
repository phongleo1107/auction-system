package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Auction;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ phiên đấu giá trong bộ nhớ RAM bằng ConcurrentHashMap.
 * Lý do: Cho phép truy xuất phiên đấu giá an toàn luồng với độ trễ thấp.
 * Triển khai: TODO hoàn thiện save và findBySellerId.
 */
public class InMemoryAuctionDao implements AuctionDao {

  private final Map<String, Auction> storage = new ConcurrentHashMap<>();

  /** Lưu mới hoặc cập nhật phiên đấu giá vào bộ nhớ. */
  @Override
  public void save(Auction auction) {
    throw new UnsupportedOperationException("TODO: Lưu Auction vào InMemoryAuctionDao");
  }

  /** Tìm phiên đấu giá trong bộ nhớ theo mã định danh. */
  @Override
  public Optional<Auction> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  /** Lọc danh sách phiên đấu giá theo mã người bán. */
  @Override
  public List<Auction> findBySellerId(String sellerId) {
    throw new UnsupportedOperationException("TODO: Lọc Auction theo sellerId");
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
