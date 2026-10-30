package com.team.auction.model;

import java.time.LocalDateTime;

public class Admin extends User {
    private static final long serialVersionUID = 1L;

    public Admin() {
        super();
    }

    public Admin(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    public Admin(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    public Admin(String id, LocalDateTime createdAt, String username, String password, String fullName) {
        super(id, createdAt, username, password, fullName);
    }

    @Override
    public String getRoleName() {
        return "ADMIN";
    }
}