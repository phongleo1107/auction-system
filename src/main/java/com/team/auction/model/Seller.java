package com.team.auction.model;

/**
 * Mục đích: Đại diện cho người bán (Seller) đăng sản phẩm và mở phiên.
 * Lý do: Phân quyền vai trò người bán trong hệ thống.
 * Triển khai: Kế thừa User, override getRoleName() trả về "SELLER".
 */
public class Seller extends User {
  private static final long serialVersionUID = 1L;

  /**
   * Mục đích: Khởi tạo đối tượng Seller mặc định.
   * Lý do: Hỗ trợ serialization và khởi tạo rỗng.
   * Triển khai: Gọi super().
   */
  public Seller() {
    super();
  }

  /**
   * Mục đích: Khởi tạo Seller với đầy đủ thông tin.
   * Lý do: Tạo tài khoản người bán mới.
   * Triển khai: Gọi super(id, username, password, fullName).
   */
  public Seller(String id, String username, String password, String fullName) {
    // TODO: Sinh viên gọi super(...) truyền đúng các tham số
  }

  /**
   * Mục đích: Trả về tên quyền hạn của Seller.
   * Lý do: Xác định vai trò người bán.
   * Triển khai: Trả về hằng chuỗi "SELLER".
   */
  @Override
  public String getRoleName() {
    // TODO: Sinh viên trả về chuỗi đại diện vai trò SELLER
    throw new UnsupportedOperationException("TODO: Cài đặt getRoleName()");
  }
}
