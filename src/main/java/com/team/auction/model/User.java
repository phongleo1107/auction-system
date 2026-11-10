package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Lớp abstract đại diện cho người dùng trong hệ thống đấu giá.
 * Lý do: Gom thuộc tính tài khoản chung và định nghĩa hành vi phân quyền.
 * Triển khai: Kế thừa Entity, lưu thông tin đăng nhập và yêu cầu lớp con định nghĩa getRoleName().
 */
public abstract class User extends Entity {
    private static final long serialVersionUID = 1L;

    protected String username;
    protected String password;
    protected String fullName;

    /** Mục đích: Khởi tạo User rỗng; Lý do: Hỗ trợ deserialize; Triển khai: Gọi constructor Entity. */
    public User() {
        super();
    }

    /** Mục đích: Khởi tạo User cơ bản; Lý do: Tạo tài khoản mới; Triển khai: Gán id và thông tin tài khoản. */
    public User(String id, String username, String password, String fullName) {
        super(id);
        this.username = username;
        this.password = password;
        this.fullName = fullName;
    }

    /** Mục đích: Khởi tạo User đầy đủ metadata; Lý do: Khôi phục dữ liệu; Triển khai: Gán id, createdAt và thông tin tài khoản. */
    public User(String id, LocalDateTime createdAt, String username, String password, String fullName) {
        super(id, createdAt);
        this.username = username;
        this.password = password;
        this.fullName = fullName;
    }

    /**
     * Mục đích: Trả về tên vai trò của user.
     * Lý do: Phục vụ đa hình và kiểm tra quyền nghiệp vụ.
     * Triển khai: Mỗi lớp con ghi đè và trả về vai trò riêng.
     */
    public abstract String getRoleName();

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}