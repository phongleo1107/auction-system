package com.team.auction.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Mục đích: Lớp cha trừu tượng cho tất cả thực thể có định danh và ngày tạo.
 * Lý do: Tái sử dụng thuộc tính chung id và createdAt cho User, Item, Auction.
 * Triển khai: Cung cấp id, createdAt và các getter/setter cơ bản.
 */
public abstract class Entity implements Serializable {
  private static final long serialVersionUID = 1L;

  protected String id;
  protected LocalDateTime createdAt;

  /**
   * Mục đích: Khởi tạo thực thể mới với thời gian tạo mặc định là hiện tại.
   * Lý do: Đảm bảo mọi thực thể luôn có mốc thời gian tạo.
   * Triển khai: Gán createdAt = LocalDateTime.now().
   */
  protected Entity() {
    this.createdAt = LocalDateTime.now();
  }

  /**
   * Mục đích: Khởi tạo thực thể với id và ngày tạo cụ thể.
   * Lý do: Hỗ trợ nạp lại dữ liệu từ tệp hoặc database.
   * Triển khai: Gán trực tiếp giá trị cho id và createdAt.
   */
  protected Entity(String id, LocalDateTime createdAt) {
    this.id = id;
    this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
  }

  /**
   * Mục đích: Lấy định danh của thực thể.
   * Lý do: Phục vụ tìm kiếm và phân biệt thực thể trong hệ thống.
   * Triển khai: Trả về trường id.
   */
  public String getId() {
    return id;
  }

  /**
   * Mục đích: Thiết lập định danh của thực thể.
   * Lý do: Cho phép cập nhật id khi tạo mới hoặc ánh xạ dữ liệu.
   * Triển khai: Gán giá trị vào trường id.
   */
  public void setId(String id) {
    this.id = id;
  }

  /**
   * Mục đích: Lấy thời điểm tạo thực thể.
   * Lý do: Phục vụ sắp xếp hoặc ghi nhật ký giao dịch.
   * Triển khai: Trả về trường createdAt.
   */
  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  /**
   * Mục đích: Cập nhật thời điểm tạo thực thể.
   * Lý do: Hỗ trợ khôi phục dữ liệu từ tệp lưu trữ.
   * Triển khai: Gán giá trị vào trường createdAt.
   */
  public void setCreatedAt(LocalDateTime createdAt) {
    this.createdAt = createdAt;
  }
}
