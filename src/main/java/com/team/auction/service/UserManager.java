package com.team.auction.service;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.persistence.dao.InMemoryUserDao;
import com.team.auction.persistence.dao.UserDao;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Mục tiêu: Singleton quản lý nghiệp vụ tài khoản, xác thực, số dư và trạng thái người dùng.
 * Lý do: Tách riêng nghiệp vụ User khỏi AuctionManager để dễ bảo trì và kiểm thử.
 * Triển khai: TODO sử dụng UserDao và PasswordEncoder cho đăng ký, đăng nhập, nạp tiền và khóa TK.
 */
public final class UserManager {

  private static UserManager instance;
  private UserDao userDao = new InMemoryUserDao();

  private UserManager() {}

  public static synchronized UserManager getInstance() {
    if (instance == null) {
      instance = new UserManager();
    }
    return instance;
  }

  public void setUserDao(UserDao userDao) {
    this.userDao = userDao;
  }

  public User register(String username, String rawPassword, String email,
      String fullName, Role role) {
    throw new UnsupportedOperationException("TODO: Đăng ký tài khoản mới và hash mật khẩu");
  }

  public User login(String username, String rawPassword) {
    throw new UnsupportedOperationException("TODO: Xác thực đăng nhập và kiểm tra UserStatus");
  }

  public void changePassword(String userId, String oldPassword, String newPassword) {
    throw new UnsupportedOperationException("TODO: Đổi mật khẩu người dùng");
  }

  public void topUp(String userId, BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Nạp tiền vào số dư người dùng");
  }

  public void setBanned(String userId, boolean banned) {
    throw new UnsupportedOperationException("TODO: Khóa hoặc mở khóa tài khoản (Admin)");
  }

  public Optional<User> findById(String userId) {
    return userDao.findById(userId);
  }

  public List<User> findAll() {
    return userDao.findAll();
  }

  public int count() {
    return userDao.count();
  }

  public synchronized void reset() {
    this.userDao = new InMemoryUserDao();
  }
}
