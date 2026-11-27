package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Đại diện cho sản phẩm nghệ thuật.
 * Lý do: Mô hình hóa subtype Art trong hệ thống đấu giá.
 * Triển khai: Kế thừa Item và bổ sung artist, creationYear.
 */
public class Art extends Item {
    private static final long serialVersionUID = 1L;

    protected String artist;
    protected int creationYear;

    public Art() {
        super();
    }

    public Art(String id, String name, String description, double startingPrice) {
        super(id, name, description, startingPrice);
    }

    public Art(String id, String name, String description, double startingPrice, String artist, int creationYear) {
        super(id, name, description, startingPrice);
        this.artist = artist;
        this.creationYear = creationYear;
    }

    public Art(String id, LocalDateTime createdAt, String name, String description, double startingPrice, String artist, int creationYear) {
        super(id, createdAt, name, description, startingPrice);
        this.artist = artist;
        this.creationYear = creationYear;
    }

    @Override
    public String getItemType() {
        return "ART";
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public int getCreationYear() {
        return creationYear;
    }

    public void setCreationYear(int creationYear) {
        this.creationYear = creationYear;
    }
}