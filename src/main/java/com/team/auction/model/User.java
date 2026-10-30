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

    public User(String username, String password, String fullName) {
        super();
        this.username = username;
        this.password = password;
        this.fullName = fullName;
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

    public abstract String getRoleName();

    @Override
    public String toString() {
        return getRoleName() + "{id='" + id + "', username='" + username + "', fullName='" + fullName + "', createdAt=" + createdAt + "}";
    }

    public static void main(String[] args) {
        User[] users = new User[] {
            new Bidder("U01", LocalDateTime.now(), "bidder01", "123456", "Nguyen Van A"),
            new Seller("U02", LocalDateTime.now(), "seller01", "123456", "Tran Thi B"),
            new Admin("U03", LocalDateTime.now(), "admin01", "123456", "Le Van C")
        };

        for (User user : users) {
            System.out.println("ID: " + user.getId() + " | FullName: " + user.getFullName() + " | Role: " + user.getRoleName());
        }
    }
}