package com.team.auction.model;

/**
 * Mục đích: Đại diện cho người tham gia đặt giá (Bidder).
 * Lý do: Phân quyền vai trò người mua trong hệ thống đấu giá.
 * Triển khai: Kế thừa User, override getRoleName() trả về "BIDDER".
 */
public class Bidder extends User {
  private static final long serialVersionUID = 1L;

  /**
   * Mục đích: Khởi tạo đối tượng Bidder mặc định.
   * Lý do: Hỗ trợ serialization và khởi tạo rỗng.
   * Triển khai: Gọi super().
   */
  public Bidder() {
    super();
  }

  /**
   * Mục đích: Khởi tạo Bidder với đầy đủ thông tin.
   * Lý do: Tạo tài khoản người đặt giá mới.
   * Triển khai: Gọi super(id, username, password, fullName).
   */
  public Bidder(String id, String username, String password, String fullName) {
    // TODO: Sinh viên gọi super(...) truyền đúng các tham số
  }

  /**
   * Mục đích: Trả về tên quyền hạn của Bidder.
   * Lý do: Xác định vai trò người đặt giá.
   * Triển khai: Trả về hằng chuỗi "BIDDER".
   */
  @Override
  public String getRoleName() {
    // TODO: Sinh viên trả về chuỗi đại diện vai trò BIDDER
    throw new UnsupportedOperationException("TODO: Cài đặt getRoleName()");
  }
}
