package com.team.auction.persistence.dao;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.persistence.db.DatabaseConnection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Mục tiêu: Cài đặt lưu trữ và truy vấn phiên đấu giá trên MySQL thông qua JDBC thuần.
 * Lý do: Đồng bộ giá hiện tại, người dẫn đầu, số lượt đặt, thời điểm kết thúc và trạng thái phiên.
 * Triển khai: Dùng PreparedStatement UPSERT và khôi phục phiên qua Auction.rehydrate().
 */
public class JdbcAuctionDao implements AuctionDao {

  private static final String SELECT_COLUMNS =
      "id, item_id, seller_id, starting_price, current_price, min_bid_step, "
          + "current_winner_id, total_bids, start_time, end_time, status, created_at";

  private static final String UPSERT_SQL =
      "INSERT INTO auctions (id, item_id, seller_id, starting_price, current_price, "
          + "min_bid_step, current_winner_id, total_bids, start_time, end_time, status, created_at) "
          + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
          + "ON DUPLICATE KEY UPDATE "
          + "current_price = VALUES(current_price), "
          + "current_winner_id = VALUES(current_winner_id), "
          + "total_bids = VALUES(total_bids), "
          + "start_time = VALUES(start_time), "
          + "end_time = VALUES(end_time), "
          + "status = VALUES(status)";

  private final DatabaseConnection db;

  /** Khởi tạo JdbcAuctionDao sử dụng DatabaseConnection mặc định. */
  public JdbcAuctionDao() {
    this(DatabaseConnection.getDefault());
  }

  /** Khởi tạo JdbcAuctionDao với DatabaseConnection chỉ định (phục vụ kiểm thử). */
  public JdbcAuctionDao(DatabaseConnection db) {
    this.db = Objects.requireNonNull(db, "DatabaseConnection không được null");
  }

  /** Lưu mới hoặc cập nhật trạng thái phiên đấu giá xuống bảng auctions. */
  @Override
  public void save(Auction auction) {
    Objects.requireNonNull(auction, "auction không được null");
    Objects.requireNonNull(auction.getId(), "auction.id không được null");

    Auction.Snapshot snapshot = auction.getSnapshot();
    AuctionStatus status = auction.getStatus() != null ? auction.getStatus() : AuctionStatus.PENDING;
    LocalDateTime createdAt = auction.getCreatedAt() != null ? auction.getCreatedAt() : LocalDateTime.now();

    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(UPSERT_SQL)) {
        ps.setString(1, auction.getId());
        ps.setString(2, auction.getItemId());
        ps.setString(3, auction.getSellerId());
        ps.setBigDecimal(4, auction.getStartingPrice());
        ps.setBigDecimal(5, snapshot.currentPrice());
        ps.setBigDecimal(6, auction.getMinBidStep());
        if (snapshot.currentWinnerId() != null) {
          ps.setString(7, snapshot.currentWinnerId());
        } else {
          ps.setNull(7, Types.VARCHAR);
        }
        ps.setInt(8, snapshot.totalBids());
        ps.setTimestamp(9, Timestamp.valueOf(auction.getStartTime()));
        ps.setTimestamp(10, Timestamp.valueOf(snapshot.endTime()));
        ps.setString(11, status.name());
        ps.setTimestamp(12, Timestamp.valueOf(createdAt));
        ps.executeUpdate();
      }
    });
  }

  /** Tìm phiên đấu giá theo mã định danh. */
  @Override
  public Optional<Auction> findById(String id) {
    if (id == null || id.isBlank()) {
      return Optional.empty();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM auctions WHERE id = ?";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, id.trim());
        try (ResultSet rs = ps.executeQuery()) {
          return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
      }
    });
  }

  /** Lấy danh sách phiên đấu giá của một người bán. */
  @Override
  public List<Auction> findBySellerId(String sellerId) {
    if (sellerId == null || sellerId.isBlank()) {
      return List.of();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM auctions WHERE seller_id = ? ORDER BY created_at DESC";
    return db.withConnection(conn -> {
      List<Auction> auctions = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, sellerId.trim());
        try (ResultSet rs = ps.executeQuery()) {
          while (rs.next()) {
            auctions.add(mapRow(rs));
          }
        }
      }
      return List.copyOf(auctions);
    });
  }

  /** Lấy toàn bộ danh sách phiên đấu giá hiện có. */
  @Override
  public List<Auction> findAll() {
    String sql = "SELECT " + SELECT_COLUMNS + " FROM auctions ORDER BY created_at DESC";
    return db.withConnection(conn -> {
      List<Auction> auctions = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql);
          ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          auctions.add(mapRow(rs));
        }
      }
      return List.copyOf(auctions);
    });
  }

  /** Đếm tổng số phiên đấu giá trong bảng auctions. */
  @Override
  public int count() {
    String sql = "SELECT COUNT(*) FROM auctions";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql);
          ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getInt(1) : 0;
      }
    });
  }

  /** Ánh xạ một dòng ResultSet sang đối tượng Auction. */
  private static Auction mapRow(ResultSet rs) throws SQLException {
    Timestamp startTs = rs.getTimestamp("start_time");
    Timestamp endTs = rs.getTimestamp("end_time");
    Timestamp createdTs = rs.getTimestamp("created_at");
    return Auction.rehydrate(
        rs.getString("id"),
        rs.getString("item_id"),
        rs.getString("seller_id"),
        rs.getBigDecimal("starting_price"),
        rs.getBigDecimal("current_price"),
        rs.getBigDecimal("min_bid_step"),
        rs.getString("current_winner_id"),
        rs.getInt("total_bids"),
        startTs != null ? startTs.toLocalDateTime() : null,
        endTs != null ? endTs.toLocalDateTime() : null,
        parseStatus(rs.getString("status")),
        createdTs != null ? createdTs.toLocalDateTime() : null);
  }

  private static AuctionStatus parseStatus(String value) {
    if (value == null || value.isBlank()) {
      return AuctionStatus.PENDING;
    }
    try {
      return AuctionStatus.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return AuctionStatus.PENDING;
    }
  }
}
