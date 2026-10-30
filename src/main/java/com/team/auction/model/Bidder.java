package com.team.auction.model;

import java.time.LocalDateTime;

public class Bidder extends User {
    private static final long serialVersionUID = 1L;

    public Bidder() {
        super();
    }

    public Bidder(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    public Bidder(String id, String username, String password, String fullName) {
        super(id, username, password, fullName);
    }

    public Bidder(String id, LocalDateTime createdAt, String username, String password, String fullName) {
        super(id, createdAt, username, password, fullName);
    }

    @Override
    public String getRoleName() {
        return "BIDDER";
    }
}