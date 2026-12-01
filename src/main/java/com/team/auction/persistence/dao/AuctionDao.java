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

  /** Lưu mới hoặc cập nhật thông tin phiên đấu giá. */
  void save(Auction auction);

  /** Tìm phiên đấu giá theo mã định danh. */
  Optional<Auction> findById(String id);

  /** Lấy danh sách phiên đấu giá của một người bán. */
  List<Auction> findBySellerId(String sellerId);

  /** Lấy toàn bộ danh sách phiên đấu giá hiện có. */
  List<Auction> findAll();

  /** Đếm tổng số phiên đấu giá. */
  int count();
}
