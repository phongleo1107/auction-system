package com.team.auction.persistence.dao;

import com.team.auction.model.entity.User;
import java.util.List;
import java.util.Optional;

/**
 * Mục tiêu: Định nghĩa hợp đồng truy xuất dữ liệu người dùng.
 * Lý do: Tách biệt tầng Service khỏi chi tiết lưu trữ In-Memory hoặc DB.
 * Triển khai: Khai báo các thao tác tìm kiếm, lưu và đếm User.
 */
public interface UserDao {

  /** Lưu mới hoặc cập nhật thông tin người dùng. */
  void save(User user);

  /** Tìm người dùng theo mã định danh. */
  Optional<User> findById(String id);

  /** Tìm người dùng theo tên đăng nhập. */
  Optional<User> findByUsername(String username);

  /** Tìm người dùng theo địa chỉ email. */
  Optional<User> findByEmail(String email);

  /** Lấy toàn bộ danh sách người dùng hiện có. */
  List<User> findAll();

  /** Đếm tổng số người dùng. */
  int count();
}
