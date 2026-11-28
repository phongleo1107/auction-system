package com.team.auction.service;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.persistence.dao.AuctionDao;
import com.team.auction.persistence.dao.InMemoryAuctionDao;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mục tiêu: Singleton quản lý vòng đời phiên đấu giá, Anti-Sniping và thông báo Observer.
 * Lý do: Điều phối tạo phiên, lọc tìm kiếm, scheduler tự chuyển trạng thái và đóng phiên.
 * Triển khai: TODO dùng AuctionDao, danh sách AuctionObserver và scheduler định kỳ.
 */
public final class AuctionManager {

  private static AuctionManager instance;
  private AuctionDao auctionDao = new InMemoryAuctionDao();
  private final List<AuctionObserver> observers = new CopyOnWriteArrayList<>();

  private AuctionManager() {}

  public static synchronized AuctionManager getInstance() {
    if (instance == null) {
      instance = new AuctionManager();
    }
    return instance;
  }

  public void setAuctionDao(AuctionDao auctionDao) {
    this.auctionDao = auctionDao;
  }

  public void addObserver(AuctionObserver observer) {
    if (observer != null) {
      observers.add(observer);
    }
  }

  public List<AuctionObserver> getObservers() {
    return observers;
  }

  public Auction createAuction(String itemId, String sellerId, BigDecimal minBidStep,
      LocalDateTime startTime, LocalDateTime endTime) {
    throw new UnsupportedOperationException("TODO: Tạo phiên đấu giá mới và lưu qua AuctionDao");
  }

  public List<Auction> listAuctions(AuctionStatus statusFilter, ItemCategory categoryFilter,
      String keyword) {
    throw new UnsupportedOperationException("TODO: Lọc và tìm kiếm danh sách phiên đấu giá");
  }

  public List<Auction> getSellerAuctions(String sellerId) {
    throw new UnsupportedOperationException("TODO: Lấy danh sách phiên đấu giá của người bán");
  }

  public void closeAuction(String auctionId, String actorId, boolean isAdmin) {
    throw new UnsupportedOperationException("TODO: Đóng phiên đấu giá (Seller hoặc Admin)");
  }

  public void startLifecycleScheduler() {
    throw new UnsupportedOperationException("TODO: Khởi động scheduler chuyển trạng thái phiên tự động");
  }

  public void tickLifecycle() {
    throw new UnsupportedOperationException("TODO: Kiểm tra startTime/endTime và chốt người thắng");
  }

  public Optional<Auction> findById(String auctionId) {
    return auctionDao.findById(auctionId);
  }

  public int count() {
    return auctionDao.count();
  }

  public synchronized void reset() {
    this.auctionDao = new InMemoryAuctionDao();
    this.observers.clear();
  }
}
