package com.team.auction.model;

/**
 * Mục đích: Đại diện cho sản phẩm thuộc nhóm tác phẩm nghệ thuật (tranh, tượng...).
 * Lý do: Bổ sung các trường đặc thù của đồ mỹ thuật (tác giả, năm sáng tác).
 * Triển khai: Kế thừa Item, thêm artist và creationYear, override getItemType().
 */
public class Art extends Item {
  private static final long serialVersionUID = 1L;

  private String artist;
  private int creationYear;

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
    super(id, name, description, startingPrice);
    this.artist = artist;
    this.creationYear = creationYear;
  }

  /**
   * Mục đích: Trả về loại sản phẩm nghệ thuật.
   * Lý do: Xác định nhóm hàng là ART.
   * Triển khai: Trả về chuỗi "ART".
   */
  @Override
  public String getItemType() {
    return "ART";
  }

  /**
   * Mục đích: Lấy tên tác giả hoặc nghệ sĩ sáng tác.
   * Lý do: Cung cấp nguồn gốc tác phẩm cho người tham gia đấu giá.
   * Triển khai: Trả về trường artist.
   */
  public String getArtist() {
    return artist;
  }

  /**
   * Mục đích: Cập nhật tên nghệ sĩ sáng tác.
   * Lý do: Cho phép chỉnh sửa thông tin nghệ sĩ.
   * Triển khai: Gán giá trị vào trường artist.
   */
  public void setArtist(String artist) {
    this.artist = artist;
  }

  /**
   * Mục đích: Lấy năm sáng tác tác phẩm.
   * Lý do: Định giá độ cổ và giá trị lịch sử của tác phẩm.
   * Triển khai: Trả về trường creationYear.
   */
  public int getCreationYear() {
    return creationYear;
  }

  /**
   * Mục đích: Cập nhật năm sáng tác tác phẩm.
   * Lý do: Cho phép chỉnh sửa năm sáng tác khi có đính chính.
   * Triển khai: Gán giá trị vào trường creationYear.
   */
  public void setCreationYear(int creationYear) {
    this.creationYear = creationYear;
  }
}
