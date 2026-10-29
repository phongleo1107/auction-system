package com.team.auction.model;

/**
 * Mục đích: Đại diện cho sản phẩm thuộc nhóm tác phẩm nghệ thuật (tranh, tượng...).
 * Lý do: Bổ sung các trường đặc thù của đồ mỹ thuật (tác giả, năm sáng tác).
 * Triển khai: Kế thừa Item, thêm artist và creationYear, override getItemType().
 */
public class Art extends Item {
  private static final long serialVersionUID = 1L;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính đặc thù của Art theo thiết kế PRD
  // Gợi ý:
  // - artist: String (Tên tác giả, họa sĩ hoặc nhà điêu khắc)
  // - creationYear: int (Năm sáng tác tác phẩm)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo tác phẩm nghệ thuật mặc định.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gọi super().
   */
  public Art() {
    super();
  }

  /**
   * Mục đích: Khởi tạo tác phẩm nghệ thuật với đầy đủ thông số.
   * Lý do: Tạo sản phẩm mỹ thuật mới để đưa vào phiên đấu giá.
   * Triển khai: Gọi super(id, name, desc, startingPrice) và gán artist, creationYear.
   */
  public Art(String id, String name, String description, double startingPrice,
             String artist, int creationYear) {
    // TODO: Sinh viên gọi super(id, name, description, startingPrice) và gán artist, creationYear
  }

  /**
   * Mục đích: Trả về loại sản phẩm nghệ thuật.
   * Lý do: Xác định nhóm hàng là ART.
   * Triển khai: Trả về chuỗi "ART".
   */
  @Override
  public String getItemType() {
    // TODO: Sinh viên trả về chuỗi "ART"
    throw new UnsupportedOperationException("TODO: Cài đặt getItemType()");
  }

  /**
   * Mục đích: Lấy tên tác giả hoặc nghệ sĩ sáng tác.
   * Lý do: Cung cấp nguồn gốc tác phẩm cho người tham gia đấu giá.
   * Triển khai: Trả về trường artist.
   */
  public String getArtist() {
    // TODO: Sinh viên trả về trường artist sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getArtist()");
  }

  /**
   * Mục đích: Cập nhật tên nghệ sĩ sáng tác.
   * Lý do: Cho phép chỉnh sửa thông tin nghệ sĩ.
   * Triển khai: Gán giá trị vào trường artist.
   */
  public void setArtist(String artist) {
    // TODO: Sinh viên gán giá trị cho trường artist sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setArtist()");
  }

  /**
   * Mục đích: Lấy năm sáng tác tác phẩm.
   * Lý do: Định giá độ cổ và giá trị lịch sử của tác phẩm.
   * Triển khai: Trả về trường creationYear.
   */
  public int getCreationYear() {
    // TODO: Sinh viên trả về trường creationYear sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getCreationYear()");
  }

  /**
   * Mục đích: Cập nhật năm sáng tác tác phẩm.
   * Lý do: Cho phép chỉnh sửa năm sáng tác khi có đính chính.
   * Triển khai: Gán giá trị vào trường creationYear.
   */
  public void setCreationYear(int creationYear) {
    // TODO: Sinh viên gán giá trị cho trường creationYear sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setCreationYear()");
  }
}
