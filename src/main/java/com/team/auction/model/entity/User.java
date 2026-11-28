package com.team.auction.model.entity;

import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import java.math.BigDecimal;

/**
 * Mục tiêu: Đại diện cho tài khoản người dùng (Normal hoặc Admin) trong hệ thống đấu giá.
 * Lý do: Quản lý thông tin xác thực, vai trò, trạng thái hoạt động, số dư và doanh thu an toàn luồng.
 * Triển khai: Dùng BigDecimal cho balance/revenue và đồng bộ các thao tác thay đổi tiền tệ.
 */
public class User extends Entity {

  private String username;
  private String passwordHash;
  private String passwordSalt;
  private String email;
  private String fullName;
  private Role role;
  private UserStatus status;
  private BigDecimal balance = BigDecimal.ZERO;
  private BigDecimal revenue = BigDecimal.ZERO;

  public User() {
    super();
    this.role = Role.NORMAL;
    this.status = UserStatus.ACTIVE;
  }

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

  /**
   * Mục tiêu: Kiểm tra và tạm giữ số tiền từ số dư của người dùng một cách nguyên tử.
   * Lý do: Ngăn chi tiêu vượt số dư khi nhiều yêu cầu đặt giá diễn ra đồng thời.
   * Triển khai: TODO kiểm tra amount > 0 và balance >= amount rồi trừ balance trong khối synchronized.
   */
  public synchronized boolean tryReserve(BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Tạm giữ số dư nguyên tử trong User.tryReserve");
  }

  /**
   * Mục tiêu: Hoàn lại số tiền đã tạm giữ khi người dùng bị vượt giá.
   * Lý do: Trả lại khả năng sử dụng số dư cho người đặt giá trước đó.
   * Triển khai: TODO cộng lại amount vào balance trong khối synchronized.
   */
  public synchronized void release(BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Hoàn lại số dư đã tạm giữ");
  }

  /**
   * Mục tiêu: Cộng doanh thu cho người bán khi phiên đấu giá kết thúc có người thắng.
   * Lý do: Ghi nhận tiền bán hàng vào tài khoản Seller.
   * Triển khai: TODO cộng amount vào revenue trong khối synchronized.
   */
  public synchronized void addRevenue(BigDecimal amount) {
    throw new UnsupportedOperationException("TODO: Cộng doanh thu cho Seller");
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public void setPasswordHash(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public String getPasswordSalt() {
    return passwordSalt;
  }

  public void setPasswordSalt(String passwordSalt) {
    this.passwordSalt = passwordSalt;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public Role getRole() {
    return role;
  }

  public void setRole(Role role) {
    this.role = role;
  }

  public UserStatus getStatus() {
    return status;
  }

  public void setStatus(UserStatus status) {
    this.status = status;
  }

  public synchronized BigDecimal getBalance() {
    return balance;
  }

  public synchronized void setBalance(BigDecimal balance) {
    this.balance = balance;
  }

  public synchronized BigDecimal getRevenue() {
    return revenue;
  }

  public synchronized void setRevenue(BigDecimal revenue) {
    this.revenue = revenue;
  }
}
