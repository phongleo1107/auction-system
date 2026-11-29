package com.team.auction.model;

import java.time.LocalDateTime;

/**
 * Mục đích: Lớp abstract đại diện cho sản phẩm được đưa lên đấu giá.
 * Lý do: Chia sẻ thông tin chung cho Electronics, Art và Vehicle.
 * Triển khai: Kế thừa Entity, lưu tên, mô tả, giá khởi điểm và định nghĩa getItemType().
 */
public abstract class Item extends Entity {
    private static final long serialVersionUID = 1L;

    protected String name;
    protected String description;
    protected double startingPrice;

    /** Mục đích: Khởi tạo Item rỗng; Lý do: Hỗ trợ deserialize; Triển khai: Gọi constructor Entity. */
    public Item() {
        super();
    }//cần giải thích thêm

    /** Mục đích: Khởi tạo Item cơ bản; Lý do: Tạo sản phẩm mới; Triển khai: Gán id và thông tin sản phẩm. */
    public Item(String id, String name, String description, double startingPrice) {
        super(id);
        this.name = name;
        this.description = description;
        setStartingPrice(startingPrice);
    }

    /** Mục đích: Khởi tạo Item đầy đủ metadata; Lý do: Khôi phục dữ liệu; Triển khai: Gán id, createdAt và thông tin sản phẩm. */
    public Item(String id, LocalDateTime createdAt, String name, String description, double startingPrice) {
        super(id, createdAt);
        this.name = name;
        this.description = description;
        setStartingPrice(startingPrice);
    }

    /**
     * Mục đích: Trả về loại sản phẩm.
     * Lý do: Hỗ trợ đa hình và lựa chọn subtype qua factory.
     * Triển khai: Mỗi lớp con ghi đè và trả về mã loại tương ứng.
     */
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
        if (!Double.isFinite(startingPrice) || startingPrice < 0.0) {
            throw new IllegalArgumentException("Giá khởi điểm phải là số hữu hạn không âm");
        }
        this.startingPrice = startingPrice;
    }
}