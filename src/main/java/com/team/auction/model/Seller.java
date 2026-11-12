package com.team.auction.model;

/**
 * Mục đích: Đại diện cho người dùng đưa sản phẩm lên đấu giá.
 * Lý do: Phân biệt seller với bidder và admin trong phân quyền.
 * Triển khai: Kế thừa User và ghi đè getRoleName() trả về SELLER.
 */
public class Seller extends User {
    private static final long serialVersionUID = 1L;

    public Seller() {
        super();
    }

    public Seller(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    @Override
    public String getRoleName() {
        return "SELLER";
    }
}