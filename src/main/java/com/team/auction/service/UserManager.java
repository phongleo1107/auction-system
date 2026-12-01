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

  /** Khởi tạo riêng tư phục vụ mô hình Singleton. */
  private UserManager() {}

  /** Trả về thể hiện duy nhất của UserManager theo chuẩn Singleton an toàn luồng. */
  public static synchronized UserManager getInstance() {
    if (instance == null) {
      instance = new UserManager();
    }
    return instance;
  }

  /** Tiêm UserDao tùy chỉnh phục vụ kiểm thử hoặc thay đổi tầng lưu trữ. */
  public void setUserDao(UserDao userDao) {
    this.userDao = userDao;
  }

  /** Đăng ký tài khoản người dùng mới và băm mật khẩu trước khi lưu. */
  public User register(String username, String rawPassword, String email,
      String fullName, Role role) {
    throw new UnsupportedOperationException("TODO: Đăng ký tài khoản mới và hash mật khẩu");
  }

  /** Xác thực thông tin đăng nhập và kiểm tra trạng thái hoạt động của tài khoản. */
  public User login(String username, String rawPassword) {
    throw new UnsupportedOperationException("TODO: Xác thực đăng nhập và kiểm tra UserStatus");
  }

  /** Đổi mật khẩu cho người dùng sau khi xác minh mật khẩu cũ. */
  public void changePassword(String userId, String oldPassword, String newPassword) {
    throw new UnsupportedOperationException("TODO: Đổi mật khẩu người dùng");
  }

  /** Nạp thêm tiền vào số dư tài khoản của người dùng. */
  public void topUp(String userId, BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Nạp tiền vào số dư người dùng");
  }

  /** Khóa hoặc mở khóa tài khoản người dùng theo yêu cầu quản trị viên. */
  public void setBanned(String userId, boolean banned) {
    throw new UnsupportedOperationException("TODO: Khóa hoặc mở khóa tài khoản (Admin)");
  }

  /** Tìm kiếm thông tin người dùng theo mã định danh. */
  public Optional<User> findById(String userId) {
    return userDao.findById(userId);
  }

  /** Lấy toàn bộ danh sách người dùng hiện có trong hệ thống. */
  public List<User> findAll() {
    return userDao.findAll();
  }

  /** Đếm tổng số người dùng hiện có trong hệ thống. */
  public int count() {
    return userDao.count();
  }

  /** Đặt lại UserDao về trạng thái rỗng phục vụ kiểm thử. */
  public synchronized void reset() {
    this.userDao = new InMemoryUserDao();
  }
}
