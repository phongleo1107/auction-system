package com.team.auction.service;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.exception.AuthenticationException;
import com.team.auction.model.exception.UserExisted;
import com.team.auction.model.exception.UserNotFoundException;
import com.team.auction.persistence.dao.InMemoryUserDao;
import com.team.auction.persistence.dao.UserDao;
import com.team.auction.security.PasswordEncoder;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Mục tiêu: Singleton quản lý nghiệp vụ tài khoản, xác thực, số dư và trạng thái người dùng.
 * Lý do: Tách riêng nghiệp vụ User khỏi AuctionManager để dễ bảo trì và kiểm thử.
 * Triển khai: Dùng UserDao và PasswordEncoder cho đăng ký, đăng nhập, đổi mật khẩu, nạp tiền và khóa/mở khóa TK.
 */
public final class UserManager {

  private static final int MIN_PASSWORD_LENGTH = 6;
  /** Giới hạn số dư tối đa khớp kiểu DECIMAL(18, 2) của cột users.balance trong MySQL. */
  public static final BigDecimal MAX_BALANCE = new BigDecimal("9999999999999999.99");
  private static final Pattern EMAIL_PATTERN =
      Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

  private static UserManager instance;
  private final Object registerLock = new Object();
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
    if (username == null || username.isBlank()) {
      throw new AuctionException("Tên đăng nhập không được để trống");
    }
    if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
      throw new AuctionException("Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
    }
    if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
      throw new AuctionException("Địa chỉ email không hợp lệ");
    }

    String trimmedUsername = username.trim();
    String trimmedEmail = email.trim();
    String effectiveFullName = (fullName == null || fullName.isBlank())
        ? trimmedUsername
        : fullName.trim();
    Role effectiveRole = role != null ? role : Role.NORMAL;

    synchronized (registerLock) {
      if (userDao.findByUsername(trimmedUsername).isPresent()) {
        throw new UserExisted("Tên đăng nhập đã tồn tại: " + trimmedUsername);
      }
      if (userDao.findByEmail(trimmedEmail).isPresent()) {
        throw new UserExisted("Email đã được sử dụng: " + trimmedEmail);
      }

      String salt = PasswordEncoder.generateSalt();
      String passwordHash = PasswordEncoder.hash(rawPassword, salt);
      User user = new User(
          trimmedUsername, passwordHash, salt, trimmedEmail, effectiveFullName, effectiveRole);
      userDao.save(user);
      return user;
    }
  }

  /** Xác thực thông tin đăng nhập và kiểm tra trạng thái hoạt động của tài khoản. */
  public User login(String username, String rawPassword) {
    if (username == null || username.isBlank() || rawPassword == null || rawPassword.isEmpty()) {
      throw new AuthenticationException("Sai tên đăng nhập hoặc mật khẩu");
    }

    User user = userDao.findByUsername(username.trim())
        .orElseThrow(() -> new AuthenticationException("Sai tên đăng nhập hoặc mật khẩu"));

    String salt;
    String storedHash;
    UserStatus status;
    synchronized (user) {
      salt = user.getPasswordSalt();
      storedHash = user.getPasswordHash();
      status = user.getStatus();
    }

    if (!PasswordEncoder.verify(rawPassword, salt, storedHash)) {
      throw new AuthenticationException("Sai tên đăng nhập hoặc mật khẩu");
    }
    if (status == UserStatus.BANNED) {
      throw new AuthenticationException("Tài khoản đã bị khóa");
    }
    return user;
  }

  /** Đổi mật khẩu cho người dùng sau khi xác minh mật khẩu cũ. */
  public void changePassword(String userId, String oldPassword, String newPassword) {
    if (oldPassword == null || oldPassword.isEmpty()) {
      throw new AuthenticationException("Mật khẩu cũ không chính xác");
    }
    if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
      throw new AuctionException("Mật khẩu mới phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự");
    }

    User user = requireUser(userId);
    synchronized (user) {
      if (!PasswordEncoder.verify(oldPassword, user.getPasswordSalt(), user.getPasswordHash())) {
        throw new AuthenticationException("Mật khẩu cũ không chính xác");
      }
      String newSalt = PasswordEncoder.generateSalt();
      String newHash = PasswordEncoder.hash(newPassword, newSalt);
      user.setPasswordSalt(newSalt);
      user.setPasswordHash(newHash);
    }
    userDao.save(user);
  }

  /** Mục tiêu: Nạp tiền vào tài khoản đang hoạt động. Lý do: Tài khoản bị khóa không được thay đổi số dư. Triển khai: Kiểm tra trạng thái rồi cập nhật dưới monitor User. */
  public void topUp(String userId, BigDecimal amount) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new AuctionException("Số tiền nạp phải lớn hơn 0");
    }
    if (amount.compareTo(MAX_BALANCE) > 0) {
      throw new AuctionException(
          "Số tiền nạp quá lớn (tổng số dư tối đa cho phép là 9,999,999,999,999,999 VNĐ)");
    }
    User user = requireUser(userId);
    synchronized (user) {
      if (user.getStatus() == UserStatus.BANNED) {
        throw new AuthenticationException("Tài khoản đã bị khóa");
      }
      BigDecimal current = user.getBalance() != null ? user.getBalance() : BigDecimal.ZERO;
      BigDecimal updatedBalance = current.add(amount);
      if (updatedBalance.compareTo(MAX_BALANCE) > 0) {
        throw new AuctionException(
            "Tổng số dư sau khi nạp vượt quá giới hạn tối đa (9,999,999,999,999,999 VNĐ)");
      }
      user.setBalance(updatedBalance);
    }
    userDao.save(user);
  }

  /** Mục tiêu: Khóa hoặc mở khóa tài khoản. Lý do: Tài khoản bị khóa không được tiếp tục tự động đặt giá. Triển khai: Cập nhật trạng thái dưới monitor User, lưu, rồi hủy Auto-Bid sau khi nhả monitor. */
  public void setBanned(String userId, boolean banned) {
    User user = requireUser(userId);
    if (banned && user.getRole() == Role.ADMIN) {
      throw new AuctionException("Không thể khóa tài khoản quản trị viên");
    }
    synchronized (user) {
      user.setStatus(banned ? UserStatus.BANNED : UserStatus.ACTIVE);
    }
    userDao.save(user);
    if (banned) {
      BidManager.getInstance().cancelAllAutoBids(userId);
    }
  }

  /** Tìm kiếm thông tin người dùng theo mã định danh. */
  public Optional<User> findById(String userId) {
    return userDao.findById(userId);
  }

  /** Lưu đồng bộ trạng thái tài khoản (số dư, doanh thu, trạng thái) xuống tầng DAO. */
  public void save(User user) {
    if (user != null) {
      userDao.save(user);
    }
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

  /** Tìm người dùng theo ID hoặc ném UserNotFoundException nếu không tồn tại. */
  private User requireUser(String userId) {
    if (userId == null || userId.isBlank()) {
      throw new UserNotFoundException("Không tìm thấy người dùng");
    }
    return userDao.findById(userId)
        .orElseThrow(() -> new UserNotFoundException("Không tìm thấy người dùng: " + userId));
  }
}
