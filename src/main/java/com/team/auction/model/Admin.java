package com.team.auction.model;

/**
 * Mục đích: Đại diện cho quản trị viên hệ thống (Admin).
 * Lý do: Phân quyền quản lý người dùng và giám sát các phiên đấu giá.
 * Triển khai: Kế thừa User, override getRoleName() trả về "ADMIN".
 */
public class Admin extends User {
  private static final long serialVersionUID = 1L;

  /**
   * Mục đích: Khởi tạo đối tượng Admin mặc định.
   * Lý do: Hỗ trợ serialization và khởi tạo rỗng.
   * Triển khai: Gọi super().
   */
  public Admin() {
    super();
  }

  /**
   * Mục đích: Khởi tạo Admin với đầy đủ thông tin.
   * Lý do: Tạo tài khoản quản trị viên mới.
   * Triển khai: Gọi super(id, username, password, fullName).
   */
  public Admin(String id, String username, String password, String fullName) {
    // TODO: Sinh viên gọi super(...) truyền đúng các tham số
  }

  /**
   * Mục đích: Trả về tên quyền hạn của Admin.
   * Lý do: Xác định vai trò quản trị viên.
   * Triển khai: Trả về hằng chuỗi "ADMIN".
   */
  @Override
  public String getRoleName() {
    // TODO: Sinh viên trả về chuỗi đại diện vai trò ADMIN
    throw new UnsupportedOperationException("TODO: Cài đặt getRoleName()");
  }
}
