package com.team.auction.model.entity;

import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Mục tiêu: Lớp trừu tượng đại diện cho sản phẩm mang ra đấu giá.
 * Lý do: Chia sẻ các thuộc tính chung của mọi sản phẩm và hỗ trợ đa hình theo danh mục.
 * Triển khai: Lưu tên, mô tả, mã người bán, giá khởi điểm, danh mục, tình trạng và ảnh sản phẩm.
 */
public abstract class Item extends Entity {

  protected String name;
  protected String description;
  protected String sellerId;
  protected BigDecimal startingPrice;
  protected ItemCategory category;
  protected ItemCondition condition;
  protected volatile String imageUrl;

  /** Khởi tạo sản phẩm rỗng với định danh mặc định. */
  protected Item() {
    super();
  }

  /** Khởi tạo sản phẩm với đầy đủ thông tin cơ bản, danh mục và tình trạng. */
  protected Item(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCategory category, ItemCondition condition) {
    this(name, description, sellerId, startingPrice, category, condition, null);
  }

  /** Khởi tạo sản phẩm với đầy đủ thông tin cơ bản, danh mục, tình trạng và ảnh sản phẩm. */
  protected Item(String name, String description, String sellerId,
      BigDecimal startingPrice, ItemCategory category, ItemCondition condition, String imageUrl) {
    super();
    this.name = name;
    this.description = description;
    this.sellerId = sellerId;
    this.startingPrice = startingPrice;
    this.category = category;
    this.condition = condition;
    this.imageUrl = normalizeImageUrl(imageUrl);
  }

  /** Lấy tên của sản phẩm đấu giá. */
  public String getName() {
    return name;
  }

  /** Cập nhật tên của sản phẩm đấu giá. */
  public void setName(String name) {
    this.name = name;
  }

  /** Lấy mô tả chi tiết của sản phẩm. */
  public String getDescription() {
    return description;
  }

  /** Cập nhật mô tả chi tiết của sản phẩm. */
  public void setDescription(String description) {
    this.description = description;
  }

  /** Lấy mã người bán sở hữu sản phẩm. */
  public String getSellerId() {
    return sellerId;
  }

  /** Cập nhật mã người bán sở hữu sản phẩm. */
  public void setSellerId(String sellerId) {
    this.sellerId = sellerId;
  }

  /** Lấy giá khởi điểm của sản phẩm. */
  public BigDecimal getStartingPrice() {
    return startingPrice;
  }

  /** Cập nhật giá khởi điểm của sản phẩm. */
  public void setStartingPrice(BigDecimal startingPrice) {
    this.startingPrice = startingPrice;
  }

  /** Lấy danh mục phân loại của sản phẩm. */
  public ItemCategory getCategory() {
    return category;
  }

  /** Lấy tình trạng vật lý của sản phẩm. */
  public ItemCondition getCondition() {
    return condition;
  }

  /** Lấy đường dẫn hoặc chuỗi Data URI ảnh minh họa của sản phẩm. */
  public String getImageUrl() {
    return imageUrl;
  }

  /** Cập nhật đường dẫn hoặc chuỗi Data URI ảnh minh họa của sản phẩm (chuỗi rỗng sẽ chuyển về null). */
  public void setImageUrl(String imageUrl) {
    this.imageUrl = normalizeImageUrl(imageUrl);
  }

  /** Chuẩn hóa chuỗi đường dẫn ảnh (cắt khoảng trắng thừa và chuyển chuỗi trống về null). */
  private static String normalizeImageUrl(String imageUrl) {
    return (imageUrl == null || imageUrl.isBlank()) ? null : imageUrl.trim();
  }

  /**
   * Mục tiêu: Trả về bản đồ thuộc tính đặc thù của từng loại sản phẩm theo cơ chế đa hình.
   * Lý do: Giúp các tầng DAO/Controller đọc thuộc tính riêng mà không cần ép kiểu bằng instanceof.
   * Triển khai: Phương thức trừu tượng được ghi đè bởi toàn bộ các lớp con của Item.
   */
  public abstract Map<String, Object> getSpecificAttributes();

  /**
   * Mục tiêu: Trả về chuỗi tóm tắt thông số đặc thù dễ đọc của sản phẩm theo cơ chế đa hình.
   * Lý do: Hiển thị nhất quán thông tin chi tiết theo từng danh mục mà không phụ thuộc lớp cụ thể.
   * Triển khai: Phương thức trừu tượng được ghi đè bởi từng lớp con tương ứng với danh mục.
   */
  public abstract String getSpecificationSummary();
}
