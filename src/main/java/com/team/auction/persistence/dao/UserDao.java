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

  void save(User user);

  Optional<User> findById(String id);

  Optional<User> findByUsername(String username);

  Optional<User> findByEmail(String email);

  List<User> findAll();

  int count();
}
