package com.team.auction.model;

public class ItemFactory {

    private ItemFactory() {}

    public static Item createItem(String type) {
        if (type == null) {
            throw new IllegalArgumentException("Loại sản phẩm không được rỗng");
        }

        switch (type.trim().toUpperCase()) {
            case "ELECTRONICS":
                return new Electronics();
            case "ART":
                return new Art();
            case "VEHICLE":
                return new Vehicle();
            default:
                throw new IllegalArgumentException("Loại không hợp lệ");
        }
    }

    public static Item createItem(String type, String id, String name, String desc, double price) {
        Item item = createItem(type);
        item.setId(id);
        item.setName(name);
        item.setDescription(desc);
        item.setStartingPrice(price);
        return item;
    }
}