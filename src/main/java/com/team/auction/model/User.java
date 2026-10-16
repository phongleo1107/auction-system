package com.team.auction.model;

/** Lớp cơ sở cho người dùng của hệ thống. */
public abstract class User extends Entity {
  private static final long serialVersionUID = 1L;
  private String username;

  /** Tạo người dùng rỗng để hoàn thiện ở các nhánh tính năng. */
  protected User() {}

  /** Trả về tên đăng nhập. */
  public String getUsername() {
    return username;
  }

  /** Cập nhật tên đăng nhập. */
  public void setUsername(String username) {
    this.username = username;
  }
}
