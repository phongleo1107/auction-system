package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Lớp trừu tượng đại diện cho người dùng hệ thống.
 * Lý do: Đóng gói thông tin chung tài khoản (username, password, fullName) và định nghĩa hàm getRoleName().
 * Triển khai: Kế thừa Entity, khai báo abstract getRoleName() để lớp con cài đặt.
 */
public abstract class User extends Entity {
  private static final long serialVersionUID = 1L;

  protected String username;
  protected String password;
  protected String fullName;

  /**
   * Mục đích: Khởi tạo người dùng rỗng.
   * Lý do: Phục vụ serialization và các framework.
   * Triển khai: Gọi constructor của Entity.
   */
  protected User() {
    super();
  }

  /**
   * Mục đích: Khởi tạo người dùng với thông tin cơ bản.
   * Lý do: Tiện lợi khi đăng ký tài khoản mới.
   * Triển khai: Gán id, username, password, fullName và gọi constructor cha.
   */
  protected User(String id, String username, String password, String fullName) {
    super(id, LocalDateTime.now());
    this.username = username;
    this.password = password;
    this.fullName = fullName;
  }

  /**
   * Mục đích: Lấy tên vai trò của người dùng (BIDDER, SELLER, ADMIN).
   * Lý do: Cho phép kiểm tra phân quyền đa hình mà không cần instanceof.
   * Triển khai: Phương thức abstract để từng lớp con override trả về chuỗi vai trò.
   */
  public abstract String getRoleName();

  /**
   * Mục đích: Lấy tên đăng nhập.
   * Lý do: Định danh tài khoản khi đăng nhập.
   * Triển khai: Trả về trường username.
   */
  public String getUsername() {
    return username;
  }

  /**
   * Mục đích: Cập nhật tên đăng nhập.
   * Lý do: Cho phép đổi hoặc gán tên tài khoản.
   * Triển khai: Gán giá trị vào trường username.
   */
  public void setUsername(String username) {
    this.username = username;
  }

  /**
   * Mục đích: Lấy mật khẩu người dùng.
   * Lý do: Đối soát thông tin khi đăng nhập.
   * Triển khai: Trả về trường password.
   */
  public String getPassword() {
    return password;
  }

  /**
   * Mục đích: Cập nhật mật khẩu người dùng.
   * Lý do: Cho phép đổi mật khẩu.
   * Triển khai: Gán giá trị vào trường password.
   */
  public void setPassword(String password) {
    this.password = password;
  }

  /**
   * Mục đích: Lấy họ và tên đầy đủ.
   * Lý do: Hiển thị tên người dùng trên giao diện.
   * Triển khai: Trả về trường fullName.
   */
  public String getFullName() {
    return fullName;
  }

  /**
   * Mục đích: Cập nhật họ và tên.
   * Lý do: Cho phép chỉnh sửa thông tin cá nhân.
   * Triển khai: Gán giá trị vào trường fullName.
   */
  public void setFullName(String fullName) {
    this.fullName = fullName;
  }
}
