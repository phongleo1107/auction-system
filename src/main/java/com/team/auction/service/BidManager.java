package com.team.auction.service;

import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.persistence.dao.AutoBidDao;
import com.team.auction.persistence.dao.BidTransactionDao;
import com.team.auction.persistence.dao.InMemoryAutoBidDao;
import com.team.auction.persistence.dao.InMemoryBidTransactionDao;
import java.math.BigDecimal;
import java.util.List;

/**
 * Mục tiêu: Singleton xử lý đặt giá thủ công, Auto-Bid và truy vấn lịch sử đặt giá.
 * Lý do: Tuân thủ thứ tự khóa L2 -> L1 -> L2 -> L3 để chống lost update và deadlock.
 * Triển khai: TODO dùng BidTransactionDao, AutoBidDao, UserManager và AuctionManager.
 */
public final class BidManager {

  private static BidManager instance;
  private BidTransactionDao bidDao = new InMemoryBidTransactionDao();
  private AutoBidDao autoBidDao = new InMemoryAutoBidDao();

  /** Khởi tạo riêng tư phục vụ mô hình Singleton. */
  private BidManager() {}

  /** Trả về thể hiện duy nhất của BidManager theo chuẩn Singleton an toàn luồng. */
  public static synchronized BidManager getInstance() {
    if (instance == null) {
      instance = new BidManager();
    }
    return instance;
  }

  /** Thực hiện đặt giá thủ công theo đúng thứ tự khóa và kích hoạt Auto-Bid nếu có. */
  public BidTransaction placeBid(String auctionId, String bidderId, BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Đặt giá theo thứ tự lock và kích hoạt AutoBid");
  }

  /** Đăng ký hoặc cập nhật cấu hình đặt giá tự động cho người dùng. */
  public AutoBid setAutoBid(String auctionId, String bidderId, BigDecimal maxAmount) {
    throw new UnsupportedOperationException("TODO: Đăng ký hoặc cập nhật AutoBid");
  }

  /** Hủy cấu hình đặt giá tự động đang hoạt động của người dùng trong phiên. */
  public void cancelAutoBid(String auctionId, String bidderId) {
    throw new UnsupportedOperationException("TODO: Hủy AutoBid đang hoạt động");
  }

  /** Lấy danh sách lịch sử đặt giá của một phiên đấu giá. */
  public List<BidTransaction> getBidHistory(String auctionId) {
    throw new UnsupportedOperationException("TODO: Lấy lịch sử đặt giá theo auctionId");
  }

  /** Đặt lại các DAO về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.bidDao = new InMemoryBidTransactionDao();
    this.autoBidDao = new InMemoryAutoBidDao();
  }
}
