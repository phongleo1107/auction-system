package com.team.auction.model;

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