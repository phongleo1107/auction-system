package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.Collectible;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Fashion;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.AuctionStatus;
import com.team.auction.model.enums.BidStatus;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.persistence.dao.JdbcAuctionDao;
import com.team.auction.persistence.dao.JdbcAutoBidDao;
import com.team.auction.persistence.dao.JdbcBidTransactionDao;
import com.team.auction.persistence.dao.JdbcItemDao;
import com.team.auction.persistence.dao.JdbcUserDao;
import com.team.auction.persistence.db.DatabaseConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho DatabaseConnection và 5 lớp Jdbc*Dao bằng Mockito.
 * Lý do: Xác nhận ánh xạ ResultSet, câu lệnh PreparedStatement và commit/rollback Transaction mà không cần MySQL chạy.
 * Triển khai: Ghi đè openConnection() trả về Connection giả lập để kiểm tra hành vi JDBC chính xác.
 */
class JdbcDaoTest {

  private static DatabaseConnection mockDb(Connection conn) {
    return new DatabaseConnection("jdbc:mysql://mock:3306/auction_db", "user", "pass") {
      @Override
      public Connection openConnection() {
        return conn;
      }
    };
  }

  @Test
  @DisplayName("DatabaseConnection: commit khi thành công và rollback khi ném ngoại lệ")
  void testTransactionCommitAndRollback() throws SQLException {
    Connection conn = mock(Connection.class);
    when(conn.getAutoCommit()).thenReturn(true);
    DatabaseConnection db = mockDb(conn);

    String result = db.executeInTransaction(() -> "OK");
    assertEquals("OK", result);
    verify(conn).setAutoCommit(false);
    verify(conn).commit();
    verify(conn, never()).rollback();
    verify(conn).setAutoCommit(true);
    verify(conn).close();

    Connection failConn = mock(Connection.class);
    when(failConn.getAutoCommit()).thenReturn(true);
    DatabaseConnection failDb = mockDb(failConn);

    assertThrows(IllegalStateException.class, () -> failDb.executeInTransaction(() -> {
      throw new IllegalStateException("boom");
    }));
    verify(failConn).rollback();
    verify(failConn, never()).commit();
    verify(failConn).close();
  }

  @Test
  @DisplayName("JdbcUserDao: save và findByUsername ánh xạ đầy đủ các cột User")
  void testJdbcUserDaoSaveAndFind() throws SQLException {
    Connection conn = mock(Connection.class);
    PreparedStatement ps = mock(PreparedStatement.class);
    ResultSet rs = mock(ResultSet.class);
    when(conn.prepareStatement(anyString())).thenReturn(ps);
    when(ps.executeQuery()).thenReturn(rs);

    LocalDateTime created = LocalDateTime.of(2026, 12, 1, 10, 0);
    when(rs.next()).thenReturn(true, false);
    when(rs.getString("id")).thenReturn("u-1");
    when(rs.getString("username")).thenReturn("alice");
    when(rs.getString("password_hash")).thenReturn("hash");
    when(rs.getString("password_salt")).thenReturn("salt");
    when(rs.getString("email")).thenReturn("alice@auction.local");
    when(rs.getString("full_name")).thenReturn("Alice");
    when(rs.getString("role")).thenReturn("ADMIN");
    when(rs.getString("status")).thenReturn("ACTIVE");
    when(rs.getBigDecimal("balance")).thenReturn(new BigDecimal("150000"));
    when(rs.getBigDecimal("revenue")).thenReturn(new BigDecimal("50000"));
    when(rs.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(created));

    JdbcUserDao dao = new JdbcUserDao(mockDb(conn));
    User user = new User("alice", "hash", "salt", "alice@auction.local", "Alice", Role.ADMIN);
    user.setBalance(new BigDecimal("150000"));
    dao.save(user);
    verify(ps, times(1)).executeUpdate();

    Optional<User> found = dao.findByUsername("alice");
    assertTrue(found.isPresent());
    assertEquals("u-1", found.get().getId());
    assertEquals(Role.ADMIN, found.get().getRole());
    assertEquals(UserStatus.ACTIVE, found.get().getStatus());
    assertEquals(0, new BigDecimal("150000").compareTo(found.get().getBalance()));
    assertEquals(0, new BigDecimal("50000").compareTo(found.get().getRevenue()));
    assertEquals(created, found.get().getCreatedAt());
  }

  @Test
  @DisplayName("JdbcItemDao: lưu và khôi phục đúng lớp con Electronics cùng thuộc tính JSON")
  void testJdbcItemDaoElectronicsRoundTrip() throws SQLException {
    Connection conn = mock(Connection.class);
    PreparedStatement ps = mock(PreparedStatement.class);
    ResultSet rs = mock(ResultSet.class);
    when(conn.prepareStatement(anyString())).thenReturn(ps);
    when(ps.executeQuery()).thenReturn(rs);

    LocalDateTime created = LocalDateTime.of(2026, 12, 1, 11, 0);
    when(rs.next()).thenReturn(true, false);
    when(rs.getString("id")).thenReturn("item-1");
    when(rs.getString("seller_id")).thenReturn("seller-1");
    when(rs.getString("name")).thenReturn("iPhone 15");
    when(rs.getString("description")).thenReturn("Fullbox");
    when(rs.getBigDecimal("starting_price")).thenReturn(new BigDecimal("25000000"));
    when(rs.getString("category")).thenReturn("ELECTRONICS");
    when(rs.getString("item_condition")).thenReturn("NEW");
    when(rs.getString("image_url")).thenReturn("https://cdn.example.com/iphone15.png");
    when(rs.getString("attributes_json"))
        .thenReturn("{\"brand\":\"Apple\",\"model\":\"15 Pro\",\"warrantyMonths\":12}");
    when(rs.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(created));

    JdbcItemDao dao = new JdbcItemDao(mockDb(conn));
    Optional<Item> loaded = dao.findById("item-1");
    assertTrue(loaded.isPresent());
    Electronics electronics = assertInstanceOf(Electronics.class, loaded.get());
    assertEquals("item-1", electronics.getId());
    assertEquals(ItemCategory.ELECTRONICS, electronics.getCategory());
    assertEquals(ItemCondition.NEW, electronics.getCondition());
    assertEquals("https://cdn.example.com/iphone15.png", electronics.getImageUrl());
    assertEquals("Apple", electronics.getBrand());
    assertEquals("15 Pro", electronics.getModel());
    assertEquals(12, electronics.getWarrantyMonths());

    Fashion fashion = new Fashion(
        "Áo khoác", "Limited", "seller-1", new BigDecimal("2000000"),
        ItemCondition.NEW, "Gucci", "L", "Da thật");
    dao.save(fashion);
    Collectible collectible = new Collectible(
        "Đồng xu cổ", "Hiếm", "seller-1", new BigDecimal("5000000"),
        ItemCondition.USED, "Nhật Bản", 1920, "Rare");
    dao.save(collectible);
    verify(ps, times(2)).executeUpdate();
  }

  @Test
  @DisplayName("JdbcAuctionDao, JdbcBidTransactionDao và JdbcAutoBidDao: ánh xạ và truy vấn hợp lệ")
  void testJdbcAuctionBidAndAutoBidDaos() throws SQLException {
    Connection conn = mock(Connection.class);
    PreparedStatement ps = mock(PreparedStatement.class);
    ResultSet rs = mock(ResultSet.class);
    when(conn.prepareStatement(anyString())).thenReturn(ps);
    when(ps.executeQuery()).thenReturn(rs);

    LocalDateTime now = LocalDateTime.of(2026, 12, 1, 12, 0);
    when(rs.next()).thenReturn(true, false);
    when(rs.getString("id")).thenReturn("auc-1");
    when(rs.getString("item_id")).thenReturn("item-1");
    when(rs.getString("seller_id")).thenReturn("seller-1");
    when(rs.getBigDecimal("starting_price")).thenReturn(new BigDecimal("1000"));
    when(rs.getBigDecimal("current_price")).thenReturn(new BigDecimal("1500"));
    when(rs.getBigDecimal("min_bid_step")).thenReturn(new BigDecimal("100"));
    when(rs.getString("current_winner_id")).thenReturn("bidder-1");
    when(rs.getInt("total_bids")).thenReturn(3);
    when(rs.getTimestamp("start_time")).thenReturn(Timestamp.valueOf(now));
    when(rs.getTimestamp("end_time")).thenReturn(Timestamp.valueOf(now.plusMinutes(30)));
    when(rs.getString("status")).thenReturn("RUNNING");
    when(rs.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(now));

    JdbcAuctionDao auctionDao = new JdbcAuctionDao(mockDb(conn));
    Optional<Auction> auctionOpt = auctionDao.findById("auc-1");
    assertTrue(auctionOpt.isPresent());
    assertEquals(AuctionStatus.RUNNING, auctionOpt.get().getStatus());
    assertEquals(3, auctionOpt.get().getTotalBids());
    assertEquals("bidder-1", auctionOpt.get().getCurrentWinnerId());

    ResultSet bidRs = mock(ResultSet.class);
    when(ps.executeQuery()).thenReturn(bidRs);
    when(bidRs.next()).thenReturn(true, false);
    when(bidRs.getString("id")).thenReturn("bid-1");
    when(bidRs.getString("auction_id")).thenReturn("auc-1");
    when(bidRs.getString("bidder_id")).thenReturn("bidder-1");
    when(bidRs.getBigDecimal("amount")).thenReturn(new BigDecimal("1500"));
    when(bidRs.getTimestamp("bid_time")).thenReturn(Timestamp.valueOf(now));
    when(bidRs.getString("status")).thenReturn("VALID");
    when(bidRs.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(now));

    JdbcBidTransactionDao bidDao = new JdbcBidTransactionDao(mockDb(conn));
    Optional<BidTransaction> latest = bidDao.findLatestByAuctionId("auc-1");
    assertTrue(latest.isPresent());
    assertEquals(BidStatus.VALID, latest.get().getStatus());

    ResultSet abRs = mock(ResultSet.class);
    when(ps.executeQuery()).thenReturn(abRs);
    when(abRs.next()).thenReturn(true, false);
    when(abRs.getString("id")).thenReturn("ab-1");
    when(abRs.getString("auction_id")).thenReturn("auc-1");
    when(abRs.getString("bidder_id")).thenReturn("bidder-1");
    when(abRs.getBigDecimal("max_amount")).thenReturn(new BigDecimal("5000"));
    when(abRs.getBigDecimal("step")).thenReturn(new BigDecimal("200"));
    when(abRs.getBoolean("active")).thenReturn(true);
    when(abRs.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(now));

    JdbcAutoBidDao autoBidDao = new JdbcAutoBidDao(mockDb(conn));
    List<AutoBid> activeList = autoBidDao.findActiveByAuctionId("auc-1");
    assertEquals(1, activeList.size());
    assertTrue(activeList.get(0).isActive());
    assertEquals(0, new BigDecimal("200").compareTo(activeList.get(0).getStep()));
    assertFalse(autoBidDao.findActiveByAuctionId(" ").iterator().hasNext());
  }
}
