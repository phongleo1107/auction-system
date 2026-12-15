package com.team.auction.persistence.dao;

import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.enums.BidStatus;
import com.team.auction.persistence.db.DatabaseConnection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Mục tiêu: Cài đặt lưu trữ và truy vấn lịch sử đặt giá trên MySQL thông qua JDBC thuần.
 * Lý do: Lưu bền vững mọi giao dịch đặt giá và truy vấn lượt bid mới nhất trong O(1) qua chỉ mục SQL.
 * Triển khai: Dùng PreparedStatement UPSERT (cập nhật trạng thái OUTBID) và ORDER BY bid_time.
 */
public class JdbcBidTransactionDao implements BidTransactionDao {

  private static final String SELECT_COLUMNS =
      "id, auction_id, bidder_id, amount, bid_time, status, created_at";

  private static final String UPSERT_SQL =
      "INSERT INTO bid_transactions (id, auction_id, bidder_id, amount, bid_time, status, created_at) "
          + "VALUES (?, ?, ?, ?, ?, ?, ?) "
          + "ON DUPLICATE KEY UPDATE status = VALUES(status)";

  private final DatabaseConnection db;

  /** Khởi tạo JdbcBidTransactionDao sử dụng DatabaseConnection mặc định. */
  public JdbcBidTransactionDao() {
    this(DatabaseConnection.getDefault());
  }

  /** Khởi tạo JdbcBidTransactionDao với DatabaseConnection chỉ định (phục vụ kiểm thử). */
  public JdbcBidTransactionDao(DatabaseConnection db) {
    this.db = Objects.requireNonNull(db, "DatabaseConnection không được null");
  }

  /** Lưu mới hoặc cập nhật trạng thái giao dịch đặt giá xuống bảng bid_transactions. */
  @Override
  public void save(BidTransaction bid) {
    Objects.requireNonNull(bid, "bid không được null");
    Objects.requireNonNull(bid.getId(), "bid.id không được null");
    Objects.requireNonNull(bid.getAuctionId(), "bid.auctionId không được null");

    LocalDateTime bidTime = bid.getBidTime() != null ? bid.getBidTime() : LocalDateTime.now();
    LocalDateTime createdAt = bid.getCreatedAt() != null ? bid.getCreatedAt() : bidTime;
    BidStatus status = bid.getStatus() != null ? bid.getStatus() : BidStatus.VALID;

    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(UPSERT_SQL)) {
        ps.setString(1, bid.getId());
        ps.setString(2, bid.getAuctionId());
        ps.setString(3, bid.getBidderId());
        ps.setBigDecimal(4, bid.getAmount());
        ps.setTimestamp(5, Timestamp.valueOf(bidTime));
        ps.setString(6, status.name());
        ps.setTimestamp(7, Timestamp.valueOf(createdAt));
        ps.executeUpdate();
      }
    });
  }

  /** Lấy danh sách bất biến lịch sử đặt giá của một phiên theo thứ tự thời gian tăng dần. */
  @Override
  public List<BidTransaction> findByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    String sql = "SELECT " + SELECT_COLUMNS
        + " FROM bid_transactions WHERE auction_id = ? ORDER BY bid_time ASC, created_at ASC";
    return db.withConnection(conn -> {
      List<BidTransaction> bids = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, auctionId.trim());
        try (ResultSet rs = ps.executeQuery()) {
          while (rs.next()) {
            bids.add(mapRow(rs));
          }
        }
      }
      return List.copyOf(bids);
    });
  }

  /** Lấy giao dịch đặt giá mới nhất của một phiên đấu giá trực tiếp qua LIMIT 1. */
  @Override
  public Optional<BidTransaction> findLatestByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return Optional.empty();
    }
    String sql = "SELECT " + SELECT_COLUMNS
        + " FROM bid_transactions WHERE auction_id = ? ORDER BY bid_time DESC, created_at DESC LIMIT 1";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, auctionId.trim());
        try (ResultSet rs = ps.executeQuery()) {
          return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
      }
    });
  }

  /** Ánh xạ một dòng ResultSet sang đối tượng BidTransaction. */
  private static BidTransaction mapRow(ResultSet rs) throws SQLException {
    Timestamp bidTs = rs.getTimestamp("bid_time");
    Timestamp createdTs = rs.getTimestamp("created_at");
    return BidTransaction.rehydrate(
        rs.getString("id"),
        rs.getString("auction_id"),
        rs.getString("bidder_id"),
        rs.getBigDecimal("amount"),
        bidTs != null ? bidTs.toLocalDateTime() : null,
        parseStatus(rs.getString("status")),
        createdTs != null ? createdTs.toLocalDateTime() : null);
  }

  private static BidStatus parseStatus(String value) {
    if (value == null || value.isBlank()) {
      return BidStatus.VALID;
    }
    try {
      return BidStatus.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return BidStatus.VALID;
    }
  }
}
