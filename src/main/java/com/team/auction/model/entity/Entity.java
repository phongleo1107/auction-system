package com.team.auction.model.entity;

import com.team.auction.util.IdGenerator;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Mục tiêu: Lớp cơ sở trừu tượng cung cấp định danh và thời điểm tạo cho mọi thực thể.
 * Lý do: Tránh lặp lại trường id và createdAt ở User, Item, Auction, BidTransaction, AutoBid.
 * Triển khai: Khởi tạo id bằng IdGenerator.nextId() và createdAt bằng LocalDateTime.now().
 */
public abstract class Entity {

  protected String id;
  protected LocalDateTime createdAt;

  /** Khởi tạo thực thể mới với định danh tự sinh và thời điểm tạo hiện tại. */
  protected Entity() {
    this.id = IdGenerator.nextId();
    this.createdAt = LocalDateTime.now();
  }

  /** Khởi tạo thực thể với định danh chỉ định sẵn và thời điểm tạo hiện tại. */
  protected Entity(String id) {
    this.id = id;
    this.createdAt = LocalDateTime.now();
  }

  /** Lấy mã định danh của thực thể. */
  public String getId() {
    return id;
  }

  /** Gán mã định danh cho thực thể. */
  public void setId(String id) {
    this.id = id;
  }

  /** Lấy thời điểm khởi tạo thực thể. */
  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  /** Cập nhật thời điểm khởi tạo khi khôi phục thực thể từ cơ sở dữ liệu. */
  public void setCreatedAt(LocalDateTime createdAt) {
    if (createdAt != null) {
      this.createdAt = createdAt;
    }
  }

  /** So sánh hai thực thể cùng lớp dựa trên mã định danh id duy nhất. */
  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (o == null || getClass() != o.getClass()) {
      return false;
    }
    Entity other = (Entity) o;
    return id != null && Objects.equals(id, other.id);
  }

  /** Tính mã băm nhất quán với equals dựa trên trường id của thực thể. */
  @Override
  public int hashCode() {
    return Objects.hashCode(id);
  }
}
