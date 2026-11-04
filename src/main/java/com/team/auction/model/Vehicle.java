package com.team.auction.model;

/**
 * Mục đích: Đại diện cho sản phẩm thuộc nhóm phương tiện giao thông (xe hơi, xe máy...).
 * Lý do: Bổ sung các trường đặc thù của phương tiện (hãng xe, năm sản xuất).
 * Triển khai: Kế thừa Item, thêm brand và manufactureYear, override getItemType().
 */
public class Vehicle extends Item {
  private static final long serialVersionUID = 1L;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính đặc thù của Vehicle theo PRD
  // Gợi ý:
  // - brand: String (Hãng xe hoặc thương hiệu xe)
  // - manufactureYear: int (Năm sản xuất xe)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo phương tiện mặc định.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gọi super().
   */
  public Vehicle() {
    super();
  }

  /**
   * Mục đích: Khởi tạo phương tiện với đầy đủ thông số.
   * Lý do: Tạo sản phẩm xe cơ giới mới để đấu giá.
   * Triển khai: Gọi super(id, name, desc, startingPrice) và gán brand, manufactureYear.
   */
  public Vehicle(String id, String name, String description, double startingPrice,
                 String brand, int manufactureYear) {
    // TODO: Sinh viên gọi super(id, name, description, startingPrice) và gán brand, manufactureYear
  }

  /**
   * Mục đích: Trả về loại sản phẩm phương tiện.
   * Lý do: Xác định nhóm hàng là VEHICLE.
   * Triển khai: Trả về chuỗi "VEHICLE".
   */
  @Override
  public String getItemType() {
    // TODO: Sinh viên trả về chuỗi "VEHICLE"
    throw new UnsupportedOperationException("TODO: Cài đặt getItemType()");
  }

  /**
   * Mục đích: Lấy thương hiệu hoặc hãng xe.
   * Lý do: Cung cấp hãng xe (Toyota, BMW...).
   * Triển khai: Trả về trường brand.
   */
  public String getBrand() {
    // TODO: Sinh viên trả về trường brand sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getBrand()");
  }

  /**
   * Mục đích: Cập nhật hãng xe.
   * Lý do: Cho phép chỉnh sửa thông tin thương hiệu phương tiện.
   * Triển khai: Gán giá trị vào trường brand.
   */
  public void setBrand(String brand) {
    // TODO: Sinh viên gán giá trị cho trường brand sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setBrand()");
  }

  /**
   * Mục đích: Lấy năm sản xuất phương tiện.
   * Lý do: Cho biết tuổi đời của xe để người mua đánh giá.
   * Triển khai: Trả về trường manufactureYear.
   */
  public int getManufactureYear() {
    // TODO: Sinh viên trả về trường manufactureYear sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getManufactureYear()");
  }

  /**
   * Mục đích: Cập nhật năm sản xuất phương tiện.
   * Lý do: Cho phép chỉnh sửa năm sản xuất khi cần.
   * Triển khai: Gán giá trị vào trường manufactureYear.
   */
  public void setManufactureYear(int manufactureYear) {
    // TODO: Sinh viên gán giá trị cho trường manufactureYear sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setManufactureYear()");
  }
}
