package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Đại diện cho phương tiện.
 * Lý do: Mô hình hóa subtype Vehicle trong hệ thống đấu giá.
 * Triển khai: Kế thừa Item và bổ sung brand, manufactureYear.
 */
public class Vehicle extends Item {
    private static final long serialVersionUID = 1L;

    protected String brand;
    protected int manufactureYear;

    public Vehicle() {
        super();
    }

    public Vehicle(String id, String name, String description, double startingPrice) {
        super(id, name, description, startingPrice);
    }

    public Vehicle(String id, String name, String description, double startingPrice, String brand, int manufactureYear) {
        super(id, name, description, startingPrice);
        this.brand = brand;
        this.manufactureYear = manufactureYear;
    }

    public Vehicle(String id, LocalDateTime createdAt, String name, String description, double startingPrice, String brand, int manufactureYear) {
        super(id, createdAt, name, description, startingPrice);
        this.brand = brand;
        this.manufactureYear = manufactureYear;
    }

    @Override
    public String getItemType() {
        return "VEHICLE";
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public int getManufactureYear() {
        return manufactureYear;
    }

    public void setManufactureYear(int manufactureYear) {
        this.manufactureYear = manufactureYear;
    }
}