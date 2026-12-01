package com.team.auction.persistence.dao;

import com.team.auction.model.entity.User;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ User trong bộ nhớ RAM bằng ConcurrentHashMap.
 * Lý do: Đáp ứng lưu trữ nhanh gọn, an toàn luồng mà không cần cài đặt Database.
 * Triển khai: Lưu theo userId trong ConcurrentHashMap và hỗ trợ tìm theo username/email không phân biệt hoa thường.
 */
public class InMemoryUserDao implements UserDao {

  private final Map<String, User> storage = new ConcurrentHashMap<>();

  /** Lưu mới hoặc cập nhật thông tin người dùng vào bộ nhớ. */
  @Override
  public void save(User user) {
    Objects.requireNonNull(user, "user không được null");
    Objects.requireNonNull(user.getId(), "user.id không được null");
    storage.put(user.getId(), user);
  }

  /** Tìm người dùng trong bộ nhớ theo mã định danh. */
  @Override
  public Optional<User> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  /** Tìm người dùng theo tên đăng nhập. */
  @Override
  public Optional<User> findByUsername(String username) {
    if (username == null || username.isBlank()) {
      return Optional.empty();
    }
    String target = username.trim();
    return storage.values().stream()
        .filter(user -> user.getUsername() != null && user.getUsername().equalsIgnoreCase(target))
        .findFirst();
  }

  /** Tìm người dùng theo địa chỉ email. */
  @Override
  public Optional<User> findByEmail(String email) {
    if (email == null || email.isBlank()) {
      return Optional.empty();
    }
    String target = email.trim();
    return storage.values().stream()
        .filter(user -> user.getEmail() != null && user.getEmail().equalsIgnoreCase(target))
        .findFirst();
  }

  /** Trả về bản sao danh sách toàn bộ người dùng đang lưu. */
  @Override
  public List<User> findAll() {
    return List.copyOf(storage.values());
  }

  /** Đếm số lượng người dùng hiện có trong bộ nhớ. */
  @Override
  public int count() {
    return storage.size();
  }
}
