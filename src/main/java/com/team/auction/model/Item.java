package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Lớp trừu tượng đại diện cho sản phẩm được đem ra đấu giá.
 * Lý do: Gom chung thuộc tính name, description, startingPrice và định nghĩa đa hình getItemType().
 * Triển khai: Kế thừa Entity, chứa các trường thông tin chung và hàm abstract getItemType().
 */
public abstract class Item extends Entity {
  private static final long serialVersionUID = 1L;

  protected String name;
  protected String description;
  protected double startingPrice;

  /**
   * Mục đích: Khởi tạo sản phẩm rỗng.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gọi super().
   */
  protected Item() {
    super();
  }

  /**
   * Mục đích: Khởi tạo sản phẩm với thông tin cơ bản.
   * Lý do: Đăng sản phẩm mới lên sàn.
   * Triển khai: Gọi super(id, now) và gán name, description, startingPrice.
   */
  protected Item(String id, String name, String description, double startingPrice) {
    super(id, LocalDateTime.now());
    this.name = name;
    this.description = description;
    this.startingPrice = startingPrice;
  }

  /**
   * Mục đích: Trả về loại sản phẩm (ELECTRONICS, ART, VEHICLE).
   * Lý do: Hỗ trợ đa hình để phân loại mà không cần check kiểu thủ công.
   * Triển khai: Phương thức abstract để lớp con override trả về chuỗi loại hàng.
   */
  public abstract String getItemType();

  /**
   * Mục đích: Lấy tên sản phẩm.
   * Lý do: Hiển thị tên sản phẩm trên phiên đấu giá.
   * Triển khai: Trả về trường name.
   */
  public String getName() {
    return name;
  }

  /**
   * Mục đích: Cập nhật tên sản phẩm.
   * Lý do: Cho phép chỉnh sửa thông tin sản phẩm.
   * Triển khai: Gán giá trị vào trường name.
   */
  public void setName(String name) {
    this.name = name;
  }

  /**
   * Mục đích: Lấy mô tả chi tiết sản phẩm.
   * Lý do: Giúp người mua hiểu rõ thông tin sản phẩm.
   * Triển khai: Trả về trường description.
   */
  public String getDescription() {
    return description;
  }

  /**
   * Mục đích: Cập nhật mô tả sản phẩm.
   * Lý do: Bổ sung chi tiết sản phẩm khi cần.
   * Triển khai: Gán giá trị vào trường description.
   */
  public void setDescription(String description) {
    this.description = description;
  }

  /**
   * Mục đích: Lấy giá khởi điểm của sản phẩm.
   * Lý do: Làm mốc giá tối thiểu khi mở phiên đấu giá.
   * Triển khai: Trả về trường startingPrice.
   */
  public double getStartingPrice() {
    return startingPrice;
  }

  /**
   * Mục đích: Cập nhật giá khởi điểm.
   * Lý do: Thiết lập giá ban đầu trước khi phiên mở.
   * Triển khai: Gán giá trị vào trường startingPrice.
   */
  public void setStartingPrice(double startingPrice) {
    this.startingPrice = startingPrice;
  }
}
