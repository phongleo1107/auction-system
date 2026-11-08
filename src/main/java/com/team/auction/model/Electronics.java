package com.team.auction.model;

import java.time.LocalDateTime;

public class Electronics extends Item {
    private static final long serialVersionUID = 1L;

    protected String brand;
    protected int warrantyMonths;

    public Electronics() {
        super();
    }

    public Electronics(String id, String name, String description, double startingPrice) {
        super(id, name, description, startingPrice);
    }

    public Electronics(String id, String name, String description, double startingPrice, String brand, int warrantyMonths) {
        super(id, name, description, startingPrice);
        this.brand = brand;
        this.warrantyMonths = warrantyMonths;
    }

    public Electronics(String id, LocalDateTime createdAt, String name, String description, double startingPrice, String brand, int warrantyMonths) {
        super(id, createdAt, name, description, startingPrice);
        this.brand = brand;
        this.warrantyMonths = warrantyMonths;
    }

    @Override
    public String getItemType() {
        return "ELECTRONICS";
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public int getWarrantyMonths() {
        return warrantyMonths;
    }

    public void setWarrantyMonths(int warrantyMonths) {
        this.warrantyMonths = warrantyMonths;
    }
}