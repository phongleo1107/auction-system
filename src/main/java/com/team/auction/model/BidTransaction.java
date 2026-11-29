package com.team.auction.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Mục đích: Lưu thông tin một lần đặt giá trong phiên đấu giá.
 * Lý do: Tạo lịch sử giao dịch và bảo toàn dữ liệu khi serialize Auction.
 * Triển khai: Implements Serializable và lưu auctionId, bidderId, amount, timestamp.
 */
public class BidTransaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String auctionId;
    private String bidderId;
    private double amount;
    private LocalDateTime timestamp;

    /** Mục đích: Khởi tạo giao dịch rỗng; Lý do: Hỗ trợ deserialize; Triển khai: Gán timestamp hiện tại. */
    public BidTransaction() {
        this.timestamp = LocalDateTime.now();
    }

    /** Mục đích: Khởi tạo giao dịch mới; Lý do: Ghi nhận bid vừa được chấp nhận; Triển khai: Gán phiên, bidder, amount và thời gian hiện tại. */
    public BidTransaction(String auctionId, String bidderId, double amount) {
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        setAmount(amount);
        this.timestamp = LocalDateTime.now();
    }

    /** Mục đích: Khôi phục giao dịch đầy đủ; Lý do: Đọc dữ liệu đã lưu; Triển khai: Dùng timestamp truyền vào hoặc thời gian hiện tại nếu null. */
    public BidTransaction(String id, String auctionId, String bidderId, double amount, LocalDateTime timestamp) {
        this.id = id;
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        setAmount(amount);
        this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(String auctionId) {
        this.auctionId = auctionId;
    }

    public String getBidderId() {
        return bidderId;
    }

    public void setBidderId(String bidderId) {
        this.bidderId = bidderId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        if (!Double.isFinite(amount) || amount <= 0.0) {
            throw new IllegalArgumentException("Giá giao dịch phải là số hữu hạn lớn hơn 0");
        }
        this.amount = amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}