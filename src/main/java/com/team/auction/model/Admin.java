package com.team.auction.model;

/**
 * Mục đích: Đại diện cho người dùng có vai trò quản trị.
 * Lý do: Phân biệt quyền Admin trong hệ thống người dùng.
 * Triển khai: Kế thừa User và ghi đè getRoleName() trả về ADMIN.
 */
public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin() {
        super();
    }

    public Admin(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    @Override
    public String getRoleName() {
        return "ADMIN";
    }
}