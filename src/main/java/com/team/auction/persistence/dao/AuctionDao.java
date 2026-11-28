package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Auction;
import java.util.List;
import java.util.Optional;

/**
 * Mục tiêu: Định nghĩa hợp đồng truy xuất dữ liệu phiên đấu giá.
 * Lý do: Hỗ trợ Service lưu, tìm và lọc các phiên đấu giá độc lập với nơi lưu trữ.
 * Triển khai: Khai báo save, findById, findBySellerId, findAll và count.
 */
public interface AuctionDao {

  void save(Auction auction);

  Optional<Auction> findById(String id);

  List<Auction> findBySellerId(String sellerId);

  List<Auction> findAll();

  int count();
}
