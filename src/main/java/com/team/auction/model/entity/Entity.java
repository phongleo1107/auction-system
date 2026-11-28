package com.team.auction.model.entity;

import com.team.auction.util.IdGenerator;
import java.time.LocalDateTime;

/**
 * Mục tiêu: Lớp cơ sở trừu tượng cung cấp định danh và thời điểm tạo cho mọi thực thể.
 * Lý do: Tránh lặp lại trường id và createdAt ở User, Item, Auction, BidTransaction, AutoBid.
 * Triển khai: Khởi tạo id bằng IdGenerator.nextId() và createdAt bằng LocalDateTime.now().
 */
public abstract class Entity {

  protected String id;
  protected LocalDateTime createdAt;

  protected Entity() {
    this.id = IdGenerator.nextId();
    this.createdAt = LocalDateTime.now();
  }

  protected Entity(String id) {
    this.id = id;
    this.createdAt = LocalDateTime.now();
  }

  public String getId() {
    return id;
  }

  public void setId(String id) {
    this.id = id;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
