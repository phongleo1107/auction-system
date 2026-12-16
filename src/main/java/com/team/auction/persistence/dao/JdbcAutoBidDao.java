package com.team.auction.persistence.dao;

import com.team.auction.model.entity.AutoBid;
import com.team.auction.persistence.db.DatabaseConnection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Mục tiêu: Cài đặt lưu trữ và truy vấn cấu hình đặt giá tự động trên MySQL thông qua JDBC thuần.
 * Lý do: Giữ nguyên cấu hình Auto-Bid của người dùng qua các lần khởi động lại Server.
 * Triển khai: Upsert theo khóa duy nhất (auction_id, bidder_id) và cập nhật cờ active bằng PreparedStatement.
 */
public class JdbcAutoBidDao implements AutoBidDao {

  private static final String SELECT_COLUMNS =
      "id, auction_id, bidder_id, max_amount, step, active, created_at";

  private static final String UPSERT_SQL =
      "INSERT INTO auto_bids (id, auction_id, bidder_id, max_amount, step, active, created_at) "
          + "VALUES (?, ?, ?, ?, ?, ?, ?) "
          + "ON DUPLICATE KEY UPDATE "
          + "id = VALUES(id), "
          + "max_amount = VALUES(max_amount), "
          + "step = VALUES(step), "
          + "active = VALUES(active), "
          + "created_at = VALUES(created_at)";

  private final DatabaseConnection db;

  /** Khởi tạo JdbcAutoBidDao sử dụng DatabaseConnection mặc định. */
  public JdbcAutoBidDao() {
    this(DatabaseConnection.getDefault());
  }

  /** Khởi tạo JdbcAutoBidDao với DatabaseConnection chỉ định (phục vụ kiểm thử). */
  public JdbcAutoBidDao(DatabaseConnection db) {
    this.db = Objects.requireNonNull(db, "DatabaseConnection không được null");
  }

  /** Lưu hoặc ghi đè cấu hình đặt giá tự động theo cặp (auctionId, bidderId). */
  @Override
  public void save(AutoBid autoBid) {
    Objects.requireNonNull(autoBid, "autoBid không được null");
    Objects.requireNonNull(autoBid.getId(), "autoBid.id không được null");
    Objects.requireNonNull(autoBid.getAuctionId(), "autoBid.auctionId không được null");
    Objects.requireNonNull(autoBid.getBidderId(), "autoBid.bidderId không được null");

    LocalDateTime createdAt = autoBid.getCreatedAt() != null ? autoBid.getCreatedAt() : LocalDateTime.now();

    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(UPSERT_SQL)) {
        ps.setString(1, autoBid.getId());
        ps.setString(2, autoBid.getAuctionId());
        ps.setString(3, autoBid.getBidderId());
        ps.setBigDecimal(4, autoBid.getMaxAmount());
        ps.setBigDecimal(5, autoBid.getStep());
        ps.setBoolean(6, autoBid.isActive());
        ps.setTimestamp(7, Timestamp.valueOf(createdAt));
        ps.executeUpdate();
      }
    });
  }

  /** Lấy danh sách cấu hình đặt giá tự động đang kích hoạt của một phiên đấu giá. */
  @Override
  public List<AutoBid> findActiveByAuctionId(String auctionId) {
    if (auctionId == null || auctionId.isBlank()) {
      return List.of();
    }
    String sql = "SELECT " + SELECT_COLUMNS
        + " FROM auto_bids WHERE auction_id = ? AND active = TRUE ORDER BY created_at ASC";
    return db.withConnection(conn -> {
      List<AutoBid> results = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, auctionId.trim());
        try (ResultSet rs = ps.executeQuery()) {
          while (rs.next()) {
            results.add(mapRow(rs));
          }
        }
      }
      return List.copyOf(results);
    });
  }

  /** Hủy kích hoạt đặt giá tự động của người dùng trong một phiên cụ thể. */
  @Override
  public void deactivate(String auctionId, String bidderId) {
    if (auctionId == null || auctionId.isBlank() || bidderId == null || bidderId.isBlank()) {
      return;
    }
    String sql = "UPDATE auto_bids SET active = FALSE WHERE auction_id = ? AND bidder_id = ?";
    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, auctionId.trim());
        ps.setString(2, bidderId.trim());
        ps.executeUpdate();
      }
    });
  }

  /** Tắt toàn bộ cấu hình đặt giá tự động của một người dùng trên mọi phiên. */
  @Override
  public void deactivateAllByBidder(String bidderId) {
    if (bidderId == null || bidderId.isBlank()) {
      return;
    }
    String sql = "UPDATE auto_bids SET active = FALSE WHERE bidder_id = ?";
    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, bidderId.trim());
        ps.executeUpdate();
      }
    });
  }

  /** Ánh xạ một dòng ResultSet sang đối tượng AutoBid. */
  private static AutoBid mapRow(ResultSet rs) throws SQLException {
    Timestamp createdTs = rs.getTimestamp("created_at");
    return AutoBid.rehydrate(
        rs.getString("id"),
        rs.getString("auction_id"),
        rs.getString("bidder_id"),
        rs.getBigDecimal("max_amount"),
        rs.getBigDecimal("step"),
        rs.getBoolean("active"),
        createdTs != null ? createdTs.toLocalDateTime() : null);
  }
}
