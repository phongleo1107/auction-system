package com.team.auction.model;

/**
 * Mục đích: Đại diện cho người dùng có quyền đặt giá.
 * Lý do: Phân biệt bidder với seller và admin khi xử lý nghiệp vụ.
 * Triển khai: Kế thừa User và ghi đè getRoleName() trả về BIDDER.
 */
public class Bidder extends User {
    private static final long serialVersionUID = 1L;

    public Bidder() {
        super();
    }

    public Bidder(String id, String username, String password) {
        super(id, username, password, null);
    }

    public Bidder(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    @Override
    public String getRoleName() {
        return "BIDDER";
    }
}