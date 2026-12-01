package com.team.auction.persistence.dao;

import com.team.auction.model.entity.User;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Cài đặt lưu trữ User trong bộ nhớ RAM bằng ConcurrentHashMap.
 * Lý do: Đáp ứng lưu trữ nhanh gọn, an toàn luồng mà không cần cài đặt Database.
 * Triển khai: TODO hoàn thiện tìm kiếm theo username/email và lưu trữ đồng bộ.
 */
public class InMemoryUserDao implements UserDao {

  private final Map<String, User> storage = new ConcurrentHashMap<>();

  /** Lưu mới hoặc cập nhật thông tin người dùng vào bộ nhớ. */
  @Override
  public void save(User user) {
    throw new UnsupportedOperationException("TODO: Lưu User vào InMemoryUserDao");
  }

  /** Tìm người dùng trong bộ nhớ theo mã định danh. */
  @Override
  public Optional<User> findById(String id) {
    return id == null ? Optional.empty() : Optional.ofNullable(storage.get(id));
  }

  /** Tìm người dùng theo tên đăng nhập. */
  @Override
  public Optional<User> findByUsername(String username) {
    throw new UnsupportedOperationException("TODO: Tìm User theo username");
  }

  /** Tìm người dùng theo địa chỉ email. */
  @Override
  public Optional<User> findByEmail(String email) {
    throw new UnsupportedOperationException("TODO: Tìm User theo email");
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
