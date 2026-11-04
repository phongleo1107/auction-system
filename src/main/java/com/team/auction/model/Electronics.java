package com.team.auction.model;

/**
 * Mục đích: Đại diện cho sản phẩm thuộc nhóm thiết bị điện tử.
 * Lý do: Bổ sung các trường đặc thù của đồ điện tử (thương hiệu, số tháng bảo hành).
 * Triển khai: Kế thừa Item, thêm brand và warrantyMonths, override getItemType().
 */
public class Electronics extends Item {
  private static final long serialVersionUID = 1L;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính đặc thù của Electronics theo PRD
  // Gợi ý:
  // - brand: String (Thương hiệu/Hãng sản xuất)
  // - warrantyMonths: int (Thời gian bảo hành tính bằng tháng)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo đồ điện tử mặc định.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gọi super().
   */
  public Electronics() {
    super();
  }

  /**
   * Mục đích: Khởi tạo đồ điện tử với đầy đủ thông số.
   * Lý do: Tạo sản phẩm điện tử mới để đấu giá.
   * Triển khai: Gọi super(id, name, desc, startingPrice) và gán brand, warrantyMonths.
   */
  public Electronics(String id, String name, String description, double startingPrice,
                     String brand, int warrantyMonths) {
    // TODO: Sinh viên gọi super(id, name, description, startingPrice) và gán brand, warrantyMonths
  }

  /**
   * Mục đích: Trả về tên loại sản phẩm điện tử.
   * Lý do: Xác định nhóm hàng là ELECTRONICS.
   * Triển khai: Trả về chuỗi "ELECTRONICS".
   */
  @Override
  public String getItemType() {
    // TODO: Sinh viên trả về chuỗi "ELECTRONICS"
    throw new UnsupportedOperationException("TODO: Cài đặt getItemType()");
  }

  /**
   * Mục đích: Lấy thương hiệu đồ điện tử.
   * Lý do: Hiển thị hãng sản xuất (Apple, Samsung...).
   * Triển khai: Trả về trường brand.
   */
  public String getBrand() {
    // TODO: Sinh viên trả về trường brand sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getBrand()");
  }

  /**
   * Mục đích: Cập nhật thương hiệu đồ điện tử.
   * Lý do: Cho phép chỉnh sửa thông tin thương hiệu.
   * Triển khai: Gán giá trị vào trường brand.
   */
  public void setBrand(String brand) {
    // TODO: Sinh viên gán giá trị cho trường brand sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setBrand()");
  }

  /**
   * Mục đích: Lấy số tháng bảo hành.
   * Lý do: Cung cấp thời hạn bảo hành cho người mua.
   * Triển khai: Trả về trường warrantyMonths.
   */
  public int getWarrantyMonths() {
    // TODO: Sinh viên trả về trường warrantyMonths sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getWarrantyMonths()");
  }

  /**
   * Mục đích: Cập nhật thời hạn bảo hành theo tháng.
   * Lý do: Cho phép chỉnh sửa thời gian bảo hành.
   * Triển khai: Gán giá trị vào trường warrantyMonths.
   */
  public void setWarrantyMonths(int warrantyMonths) {
    // TODO: Sinh viên gán giá trị cho trường warrantyMonths sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setWarrantyMonths()");
  }
}
