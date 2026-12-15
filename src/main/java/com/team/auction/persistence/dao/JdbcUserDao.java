package com.team.auction.persistence.dao;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.persistence.db.DatabaseConnection;
import java.math.BigDecimal;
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
 * Mục tiêu: Cài đặt lưu trữ và truy vấn người dùng trên MySQL thông qua JDBC thuần.
 * Lý do: Đảm bảo thông tin tài khoản, số dư và doanh thu bền vững sau khi khởi động lại Server.
 * Triển khai: Dùng PreparedStatement và DatabaseConnection hỗ trợ Transaction theo luồng.
 */
public class JdbcUserDao implements UserDao {

  private static final String SELECT_COLUMNS =
      "id, username, password_hash, password_salt, email, full_name, role, status, "
          + "balance, revenue, created_at";

  private static final String UPSERT_SQL =
      "INSERT INTO users (id, username, password_hash, password_salt, email, full_name, "
          + "role, status, balance, revenue, created_at) "
          + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
          + "ON DUPLICATE KEY UPDATE "
          + "username = VALUES(username), "
          + "password_hash = VALUES(password_hash), "
          + "password_salt = VALUES(password_salt), "
          + "email = VALUES(email), "
          + "full_name = VALUES(full_name), "
          + "role = VALUES(role), "
          + "status = VALUES(status), "
          + "balance = VALUES(balance), "
          + "revenue = VALUES(revenue)";

  private final DatabaseConnection db;

  /** Khởi tạo JdbcUserDao sử dụng DatabaseConnection mặc định. */
  public JdbcUserDao() {
    this(DatabaseConnection.getDefault());
  }

  /** Khởi tạo JdbcUserDao với DatabaseConnection chỉ định (phục vụ kiểm thử). */
  public JdbcUserDao(DatabaseConnection db) {
    this.db = Objects.requireNonNull(db, "DatabaseConnection không được null");
  }

  /** Lưu mới hoặc cập nhật thông tin người dùng xuống bảng users. */
  @Override
  public void save(User user) {
    Objects.requireNonNull(user, "user không được null");
    Objects.requireNonNull(user.getId(), "user.id không được null");

    String passwordHash;
    String passwordSalt;
    BigDecimal balance;
    BigDecimal revenue;
    synchronized (user) {
      passwordHash = user.getPasswordHash();
      passwordSalt = user.getPasswordSalt();
      balance = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
      revenue = user.getRevenue() != null ? user.getRevenue() : BigDecimal.ZERO;
    }
    LocalDateTime createdAt = user.getCreatedAt() != null ? user.getCreatedAt() : LocalDateTime.now();

    db.withConnectionVoid(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(UPSERT_SQL)) {
        ps.setString(1, user.getId());
        ps.setString(2, user.getUsername());
        ps.setString(3, passwordHash);
        ps.setString(4, passwordSalt);
        ps.setString(5, user.getEmail());
        ps.setString(6, user.getFullName());
        ps.setString(7, (user.getRole() != null ? user.getRole() : Role.NORMAL).name());
        ps.setString(8, (user.getStatus() != null ? user.getStatus() : UserStatus.ACTIVE).name());
        ps.setBigDecimal(9, balance);
        ps.setBigDecimal(10, revenue);
        ps.setTimestamp(11, Timestamp.valueOf(createdAt));
        ps.executeUpdate();
      }
    });
  }

  /** Tìm người dùng theo mã định danh. */
  @Override
  public Optional<User> findById(String id) {
    if (id == null || id.isBlank()) {
      return Optional.empty();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE id = ?";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, id.trim());
        try (ResultSet rs = ps.executeQuery()) {
          return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
      }
    });
  }

  /** Tìm người dùng theo tên đăng nhập không phân biệt hoa thường. */
  @Override
  public Optional<User> findByUsername(String username) {
    if (username == null || username.isBlank()) {
      return Optional.empty();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE LOWER(username) = LOWER(?)";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, username.trim());
        try (ResultSet rs = ps.executeQuery()) {
          return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
      }
    });
  }

  /** Tìm người dùng theo địa chỉ email không phân biệt hoa thường. */
  @Override
  public Optional<User> findByEmail(String email) {
    if (email == null || email.isBlank()) {
      return Optional.empty();
    }
    String sql = "SELECT " + SELECT_COLUMNS + " FROM users WHERE LOWER(email) = LOWER(?)";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, email.trim());
        try (ResultSet rs = ps.executeQuery()) {
          return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
      }
    });
  }

  /** Lấy toàn bộ danh sách người dùng hiện có. */
  @Override
  public List<User> findAll() {
    String sql = "SELECT " + SELECT_COLUMNS + " FROM users ORDER BY created_at ASC";
    return db.withConnection(conn -> {
      List<User> users = new ArrayList<>();
      try (PreparedStatement ps = conn.prepareStatement(sql);
          ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          users.add(mapRow(rs));
        }
      }
      return List.copyOf(users);
    });
  }

  /** Đếm tổng số người dùng trong bảng users. */
  @Override
  public int count() {
    String sql = "SELECT COUNT(*) FROM users";
    return db.withConnection(conn -> {
      try (PreparedStatement ps = conn.prepareStatement(sql);
          ResultSet rs = ps.executeQuery()) {
        return rs.next() ? rs.getInt(1) : 0;
      }
    });
  }

  /** Ánh xạ một dòng ResultSet sang đối tượng User. */
  private static User mapRow(ResultSet rs) throws SQLException {
    User user = new User(
        rs.getString("username"),
        rs.getString("password_hash"),
        rs.getString("password_salt"),
        rs.getString("email"),
        rs.getString("full_name"),
        parseRole(rs.getString("role")));
    user.setId(rs.getString("id"));
    user.setStatus(parseStatus(rs.getString("status")));
    BigDecimal balance = rs.getBigDecimal("balance");
    user.setBalance(balance != null ? balance : BigDecimal.ZERO);
    BigDecimal revenue = rs.getBigDecimal("revenue");
    user.setRevenue(revenue != null ? revenue : BigDecimal.ZERO);
    Timestamp createdAt = rs.getTimestamp("created_at");
    if (createdAt != null) {
      user.setCreatedAt(createdAt.toLocalDateTime());
    }
    return user;
  }

  private static Role parseRole(String value) {
    if (value == null || value.isBlank()) {
      return Role.NORMAL;
    }
    try {
      return Role.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return Role.NORMAL;
    }
  }

  private static UserStatus parseStatus(String value) {
    if (value == null || value.isBlank()) {
      return UserStatus.ACTIVE;
    }
    try {
      return UserStatus.valueOf(value.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      return UserStatus.ACTIVE;
    }
  }
}
