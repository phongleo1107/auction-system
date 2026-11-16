package com.team.auction.model;

import java.time.LocalDateTime;

public abstract class Item extends Entity {
    private static final long serialVersionUID = 1L;

    protected String name;
    protected String description;
    protected double startingPrice;

    public Item() {
        super();
    }//cần giải thích thêm

    public Item(String id, String name, String description, double startingPrice) {
        super(id);
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
    }

    public Item(String id, LocalDateTime createdAt, String name, String description, double startingPrice) {
        super(id, createdAt);
        this.name = name;
        this.description = description;
        this.startingPrice = startingPrice;
    }

    public abstract String getItemType();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getStartingPrice() {
        return startingPrice;
    }

    public void setStartingPrice(double startingPrice) {
        this.startingPrice = startingPrice;
    }
}