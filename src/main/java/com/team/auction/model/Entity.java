package com.team.auction.model;

import java.io.Serializable;
import java.util.UUID;

/** Lớp cơ sở cho các thực thể có định danh trong hệ thống. */
public abstract class Entity implements Serializable {
  private static final long serialVersionUID = 1L;
  private UUID id;

  /** Tạo thực thể mới với định danh ngẫu nhiên. */
  protected Entity() {
    id = UUID.randomUUID();
  }

  /** Trả về định danh của thực thể. */
  public UUID getId() {
    return id;
  }

  /** Cập nhật định danh của thực thể. */
  public void setId(UUID id) {
    this.id = id;
  }
}
