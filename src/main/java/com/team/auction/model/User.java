package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Lớp trừu tượng đại diện cho người dùng hệ thống.
 * Lý do: Đóng gói thông tin chung tài khoản (username, password, fullName) và định nghĩa hàm getRoleName().
 * Triển khai: Kế thừa Entity, khai báo abstract getRoleName() để lớp con cài đặt.
 */
public abstract class User extends Entity {
  private static final long serialVersionUID = 1L;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính (attributes) theo thiết kế PRD
  // Gợi ý:
  // - username: String (Tên đăng nhập)
  // - password: String (Mật khẩu tài khoản)
  // - fullName: String (Họ tên đầy đủ người dùng)
  // Sử dụng phạm vi protected để các lớp con (Bidder, Seller, Admin) sử dụng.
  // =========================================================================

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
    // TODO: Sinh viên gọi super(id, createdAt) và gán các thuộc tính username, password, fullName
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
    // TODO: Sinh viên trả về username sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getUsername()");
  }

  /**
   * Mục đích: Cập nhật tên đăng nhập.
   * Lý do: Cho phép đổi hoặc gán tên tài khoản.
   * Triển khai: Gán giá trị vào trường username.
   */
  public void setUsername(String username) {
    // TODO: Sinh viên gán giá trị cho trường username sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setUsername()");
  }

  /**
   * Mục đích: Lấy mật khẩu người dùng.
   * Lý do: Đối soát thông tin khi đăng nhập.
   * Triển khai: Trả về trường password.
   */
  public String getPassword() {
    // TODO: Sinh viên trả về password sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getPassword()");
  }

  /**
   * Mục đích: Cập nhật mật khẩu người dùng.
   * Lý do: Cho phép đổi mật khẩu.
   * Triển khai: Gán giá trị vào trường password.
   */
  public void setPassword(String password) {
    // TODO: Sinh viên gán giá trị cho trường password sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setPassword()");
  }

  /**
   * Mục đích: Lấy họ và tên đầy đủ.
   * Lý do: Hiển thị tên người dùng trên giao diện.
   * Triển khai: Trả về trường fullName.
   */
  public String getFullName() {
    // TODO: Sinh viên trả về fullName sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getFullName()");
  }

  /**
   * Mục đích: Cập nhật họ và tên.
   * Lý do: Cho phép chỉnh sửa thông tin cá nhân.
   * Triển khai: Gán giá trị vào trường fullName.
   */
  public void setFullName(String fullName) {
    // TODO: Sinh viên gán giá trị cho trường fullName sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setFullName()");
  }
}
