package com.team.auction.model;

import java.time.LocalDateTime;

public class Seller extends User {
    private static final long serialVersionUID = 1L;

    public Seller() {
        super();
    }

    public Seller(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    public Seller(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    public Seller(String id, LocalDateTime createdAt, String username, String password, String fullName) {
        super(id, createdAt, username, password, fullName);
    }

    @Override
    public String getRoleName() {
        return "SELLER";
    }
}