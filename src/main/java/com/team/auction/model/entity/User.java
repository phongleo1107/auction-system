package com.team.auction.model.entity;

import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.security.PasswordEncoder;
import java.math.BigDecimal;

/**
 * Mục tiêu: Đại diện cho tài khoản người dùng (Normal hoặc Admin) trong hệ thống đấu giá.
 * Lý do: Quản lý thông tin xác thực, vai trò, trạng thái hoạt động, số dư và doanh thu an toàn luồng.
 * Triển khai: Dùng BigDecimal cho balance/revenue và đồng bộ các thao tác thay đổi tiền tệ.
 */
public class User extends Entity {

  private volatile String username;
  private String passwordHash;
  private String passwordSalt;
  private volatile String email;
  private volatile String fullName;
  private volatile Role role;
  private volatile UserStatus status;
  private BigDecimal balance = BigDecimal.ZERO;
  private BigDecimal revenue = BigDecimal.ZERO;

  /** Khởi tạo tài khoản người dùng mặc định với vai trò NORMAL và trạng thái ACTIVE. */
  public User() {
    super();
    this.role = Role.NORMAL;
    this.status = UserStatus.ACTIVE;
  }

  /** Khởi tạo tài khoản người dùng với thông tin đăng nhập, thông tin cá nhân và vai trò. */
  public User(String username, String passwordHash, String passwordSalt,
      String email, String fullName, Role role) {
    super();
    this.username = username;
    this.passwordHash = passwordHash;
    this.passwordSalt = passwordSalt;
    this.email = email;
    this.fullName = fullName;
    this.role = role != null ? role : Role.NORMAL;
    this.status = UserStatus.ACTIVE;
  }

  /** Kiểm tra và tạm giữ một khoản tiền từ số dư người dùng một cách nguyên tử và an toàn luồng. */
  public synchronized boolean tryReserve(BigDecimal amount) {
    validatePositiveAmount(amount, "Số tiền tạm giữ");
    BigDecimal current = balance != null ? balance : BigDecimal.ZERO;
    if (current.compareTo(amount) < 0) {
      return false;
    }
    balance = current.subtract(amount);
    return true;
  }

  /** Hoàn trả lại số tiền đã tạm giữ vào số dư khả dụng của người dùng. */
  public synchronized void release(BigDecimal amount) {
    validatePositiveAmount(amount, "Số tiền hoàn trả");
    BigDecimal current = balance != null ? balance : BigDecimal.ZERO;
    balance = current.add(amount);
  }

  /** Cộng thêm khoản tiền bán hàng vào tổng doanh thu của người bán. */
  public synchronized void addRevenue(BigDecimal amount) {
    validatePositiveAmount(amount, "Số tiền doanh thu");
    BigDecimal current = revenue != null ? revenue : BigDecimal.ZERO;
    revenue = current.add(amount);
  }

  /** Kiểm tra tài khoản hiện có đủ số dư cho một mức tiền chỉ định hay không. */
  public synchronized boolean hasEnoughBalance(BigDecimal amount) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
      return false;
    }
    BigDecimal current = balance != null ? balance : BigDecimal.ZERO;
    return current.compareTo(amount) >= 0;
  }

  /** Xác thực mật khẩu thô với salt và hash hiện tại của người dùng một cách an toàn luồng. */
  public synchronized boolean checkPassword(String rawPassword) {
    return PasswordEncoder.verify(rawPassword, passwordSalt, passwordHash);
  }

  /** Kiểm tra tài khoản người dùng có đang hoạt động hay không. */
  public boolean isActive() {
    return status == UserStatus.ACTIVE;
  }

  /** Kiểm tra số tiền giao dịch phải khác null và lớn hơn 0. */
  private static void validatePositiveAmount(BigDecimal amount, String fieldName) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException(fieldName + " phải lớn hơn 0");
    }
  }

  /** Lấy tên đăng nhập của người dùng. */
  public String getUsername() {
    return username;
  }

  /** Cập nhật tên đăng nhập của người dùng. */
  public void setUsername(String username) {
    this.username = username;
  }

  /** Lấy chuỗi mật khẩu đã băm của người dùng một cách an toàn luồng. */
  public synchronized String getPasswordHash() {
    return passwordHash;
  }

  /** Cập nhật chuỗi mật khẩu đã băm của người dùng một cách an toàn luồng. */
  public synchronized void setPasswordHash(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  /** Lấy chuỗi salt dùng để băm mật khẩu người dùng một cách an toàn luồng. */
  public synchronized String getPasswordSalt() {
    return passwordSalt;
  }

  /** Cập nhật chuỗi salt dùng để băm mật khẩu người dùng một cách an toàn luồng. */
  public synchronized void setPasswordSalt(String passwordSalt) {
    this.passwordSalt = passwordSalt;
  }

  /** Lấy địa chỉ email của người dùng. */
  public String getEmail() {
    return email;
  }

  /** Cập nhật địa chỉ email của người dùng. */
  public void setEmail(String email) {
    this.email = email;
  }

  /** Lấy họ tên đầy đủ của người dùng. */
  public String getFullName() {
    return fullName;
  }

  /** Cập nhật họ tên đầy đủ của người dùng. */
  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  /** Lấy vai trò phân quyền của người dùng. */
  public Role getRole() {
    return role;
  }

  /** Cập nhật vai trò phân quyền của người dùng (mặc định NORMAL nếu null). */
  public void setRole(Role role) {
    this.role = role != null ? role : Role.NORMAL;
  }

  /** Lấy trạng thái hoạt động hiện tại của tài khoản. */
  public UserStatus getStatus() {
    return status;
  }

  /** Cập nhật trạng thái hoạt động của tài khoản (mặc định ACTIVE nếu null). */
  public void setStatus(UserStatus status) {
    this.status = status != null ? status : UserStatus.ACTIVE;
  }

  /** Lấy số dư khả dụng hiện tại của người dùng một cách an toàn luồng. */
  public synchronized BigDecimal getBalance() {
    return balance;
  }

  /** Cập nhật số dư khả dụng của người dùng một cách an toàn luồng (không cho phép âm hoặc null). */
  public synchronized void setBalance(BigDecimal balance) {
    validateNonNegativeAmount(balance, "Số dư");
    this.balance = balance;
  }

  /** Lấy tổng doanh thu bán hàng hiện tại của người dùng một cách an toàn luồng. */
  public synchronized BigDecimal getRevenue() {
    return revenue;
  }

  /** Cập nhật tổng doanh thu bán hàng của người dùng một cách an toàn luồng (không cho phép âm hoặc null). */
  public synchronized void setRevenue(BigDecimal revenue) {
    validateNonNegativeAmount(revenue, "Doanh thu");
    this.revenue = revenue;
  }

  /** Kiểm tra số tiền số dư/doanh thu phải khác null và không âm. */
  private static void validateNonNegativeAmount(BigDecimal amount, String fieldName) {
    if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException(fieldName + " không được âm hoặc null");
    }
  }

  /** Trả về biểu diễn chuỗi an toàn của người dùng mà không lộ hash hay salt mật khẩu. */
  @Override
  public String toString() {
    return "User{id='" + id + "', username='" + username + "', role=" + role
        + ", status=" + status + '}';
  }
}
