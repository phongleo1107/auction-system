package com.team.auction.model;

import java.time.LocalDateTime;

public abstract class User extends Entity {
    private static final long serialVersionUID = 1L;

    protected String username;
    protected String password;
    protected String fullName;

    public User() {
        super();
    }

    public User(String id, String username, String password, String fullName) {
        super(id);
        this.username = username;
        this.password = password;
        this.fullName = fullName;
    }

    public User(String id, LocalDateTime createdAt, String username, String password, String fullName) {
        super(id, createdAt);
        this.username = username;
        this.password = password;
        this.fullName = fullName;
    }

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