package com.team.auction.model;

/**
 * Mục đích: Đại diện cho sản phẩm thuộc nhóm thiết bị điện tử.
 * Lý do: Bổ sung các trường đặc thù của đồ điện tử (thương hiệu, số tháng bảo hành).
 * Triển khai: Kế thừa Item, thêm brand và warrantyMonths, override getItemType().
 */
public class Electronics extends Item {
  private static final long serialVersionUID = 1L;

  private String brand;
  private int warrantyMonths;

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
    super(id, name, description, startingPrice);
    this.brand = brand;
    this.warrantyMonths = warrantyMonths;
  }

  /**
   * Mục đích: Trả về tên loại sản phẩm điện tử.
   * Lý do: Xác định nhóm hàng là ELECTRONICS.
   * Triển khai: Trả về chuỗi "ELECTRONICS".
   */
  @Override
  public String getItemType() {
    return "ELECTRONICS";
  }

  /**
   * Mục đích: Lấy thương hiệu đồ điện tử.
   * Lý do: Hiển thị hãng sản xuất (Apple, Samsung...).
   * Triển khai: Trả về trường brand.
   */
  public String getBrand() {
    return brand;
  }

  /**
   * Mục đích: Cập nhật thương hiệu đồ điện tử.
   * Lý do: Cho phép chỉnh sửa thông tin thương hiệu.
   * Triển khai: Gán giá trị vào trường brand.
   */
  public void setBrand(String brand) {
    this.brand = brand;
  }

  /**
   * Mục đích: Lấy số tháng bảo hành.
   * Lý do: Cung cấp thời hạn bảo hành cho người mua.
   * Triển khai: Trả về trường warrantyMonths.
   */
  public int getWarrantyMonths() {
    return warrantyMonths;
  }

  /**
   * Mục đích: Cập nhật thời hạn bảo hành theo tháng.
   * Lý do: Cho phép chỉnh sửa thời gian bảo hành.
   * Triển khai: Gán giá trị vào trường warrantyMonths.
   */
  public void setWarrantyMonths(int warrantyMonths) {
    this.warrantyMonths = warrantyMonths;
  }
}
