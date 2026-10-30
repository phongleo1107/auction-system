package com;

import com.team.auction.model.Admin;
import com.team.auction.model.Bidder;
import com.team.auction.model.Seller;
import com.team.auction.model.User;
import java.time.LocalDateTime;

public class MainTest {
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