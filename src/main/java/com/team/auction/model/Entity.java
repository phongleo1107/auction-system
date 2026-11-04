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

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính (attributes) theo thiết kế PRD
  // Gợi ý:
  // - id: String (Mã định danh duy nhất của thực thể)
  // - createdAt: LocalDateTime (Thời điểm thực thể được khởi tạo)
  // Sử dụng phạm vi truy cập protected để các lớp con có thể kế thừa trực tiếp.
  // =========================================================================

  /**
   * Mục đích: Khởi tạo thực thể mới với thời gian tạo mặc định là hiện tại.
   * Lý do: Đảm bảo mọi thực thể luôn có mốc thời gian tạo.
   * Triển khai: Gán createdAt = LocalDateTime.now().
   */
  protected Entity() {
    // TODO: Sinh viên tự khởi tạo createdAt là thời điểm hiện tại
  }

  /**
   * Mục đích: Khởi tạo thực thể với id và ngày tạo cụ thể.
   * Lý do: Hỗ trợ nạp lại dữ liệu từ tệp hoặc database.
   * Triển khai: Gán trực tiếp giá trị cho id và createdAt.
   */
  protected Entity(String id, LocalDateTime createdAt) {
    // TODO: Sinh viên tự gán id và createdAt (xử lý null nếu cần)
  }

  /**
   * Mục đích: Lấy định danh của thực thể.
   * Lý do: Phục vụ tìm kiếm và phân biệt thực thể trong hệ thống.
   * Triển khai: Trả về trường id.
   */
  public String getId() {
    // TODO: Sinh viên trả về trường id sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getId()");
  }

  /**
   * Mục đích: Thiết lập định danh của thực thể.
   * Lý do: Cho phép cập nhật id khi tạo mới hoặc ánh xạ dữ liệu.
   * Triển khai: Gán giá trị vào trường id.
   */
  public void setId(String id) {
    // TODO: Sinh viên gán giá trị cho trường id sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setId()");
  }

  /**
   * Mục đích: Lấy thời điểm tạo thực thể.
   * Lý do: Phục vụ sắp xếp hoặc ghi nhật ký giao dịch.
   * Triển khai: Trả về trường createdAt.
   */
  public LocalDateTime getCreatedAt() {
    // TODO: Sinh viên trả về trường createdAt sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getCreatedAt()");
  }

  /**
   * Mục đích: Cập nhật thời điểm tạo thực thể.
   * Lý do: Hỗ trợ khôi phục dữ liệu từ tệp lưu trữ.
   * Triển khai: Gán giá trị vào trường createdAt.
   */
  public void setCreatedAt(LocalDateTime createdAt) {
    // TODO: Sinh viên gán giá trị cho trường createdAt sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setCreatedAt()");
  }
}
