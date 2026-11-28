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

  @Override
  public void save(Auction auction) {
    throw new UnsupportedOperationException("TODO: Lưu Auction vào InMemoryAuctionDao");
  }

  @Override
  public Optional<Auction> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  @Override
  public List<Auction> findBySellerId(String sellerId) {
    throw new UnsupportedOperationException("TODO: Lọc Auction theo sellerId");
  }

  @Override
  public List<Auction> findAll() {
    return List.copyOf(storage.values());
  }

  @Override
  public int count() {
    return storage.size();
  }
}
