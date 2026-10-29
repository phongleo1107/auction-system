package com.team.auction.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Mục đích: Lưu trữ thông tin một lượt đặt giá (bid).
 * Lý do: Dùng làm lịch sử đấu giá (bid history) và xác định người trả giá cao nhất.
 * Triển khai: Implements Serializable, gồm id, auctionId, bidderId, amount, timestamp.
 */
public class BidTransaction implements Serializable {
  private static final long serialVersionUID = 1L;

  private String id;
  private String auctionId;
  private String bidderId;
  private double amount;
  private LocalDateTime timestamp;

  /**
   * Mục đích: Khởi tạo lượt đặt giá mặc định.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gán timestamp = LocalDateTime.now().
   */
  public BidTransaction() {
    this.timestamp = LocalDateTime.now();
  }

  /**
   * Mục đích: Khởi tạo lượt đặt giá với thông tin đầy đủ.
   * Lý do: Ghi nhận giao dịch đặt giá mới từ Bidder vào phiên.
   * Triển khai: Gán id, auctionId, bidderId, amount và timestamp.
   */
  public BidTransaction(String id, String auctionId, String bidderId, double amount,
                        LocalDateTime timestamp) {
    this.id = id;
    this.auctionId = auctionId;
    this.bidderId = bidderId;
    this.amount = amount;
    this.timestamp = timestamp != null ? timestamp : LocalDateTime.now();
  }

  /**
   * Mục đích: Lấy mã lượt đặt giá.
   * Lý do: Phân biệt các giao dịch đặt giá khác nhau.
   * Triển khai: Trả về trường id.
   */
  public String getId() {
    return id;
  }

  /**
   * Mục đích: Gán mã lượt đặt giá.
   * Lý do: Thiết lập id khi tạo giao dịch mới.
   * Triển khai: Gán giá trị vào trường id.
   */
  public void setId(String id) {
    this.id = id;
  }

  /**
   * Mục đích: Lấy mã phiên đấu giá tương ứng.
   * Lý do: Xác định lượt đặt giá thuộc về phiên nào.
   * Triển khai: Trả về trường auctionId.
   */
  public String getAuctionId() {
    return auctionId;
  }

  /**
   * Mục đích: Gán mã phiên đấu giá.
   * Lý do: Liên kết lượt đặt giá với phiên.
   * Triển khai: Gán giá trị vào trường auctionId.
   */
  public void setAuctionId(String auctionId) {
    this.auctionId = auctionId;
  }

  /**
   * Mục đích: Lấy mã người đặt giá.
   * Lý do: Xác định ai là người đưa ra mức giá này.
   * Triển khai: Trả về trường bidderId.
   */
  public String getBidderId() {
    return bidderId;
  }

  /**
   * Mục đích: Gán mã người đặt giá.
   * Lý do: Gắn thông tin người dùng với giao dịch.
   * Triển khai: Gán giá trị vào trường bidderId.
   */
  public void setBidderId(String bidderId) {
    this.bidderId = bidderId;
  }

  /**
   * Mục đích: Lấy số tiền đặt giá.
   * Lý do: So sánh với giá hiện tại của phiên.
   * Triển khai: Trả về trường amount.
   */
  public double getAmount() {
    return amount;
  }

  /**
   * Mục đích: Gán số tiền đặt giá.
   * Lý do: Cập nhật mức giá được đặt.
   * Triển khai: Gán giá trị vào trường amount.
   */
  public void setAmount(double amount) {
    this.amount = amount;
  }

  /**
   * Mục đích: Lấy thời điểm đặt giá.
   * Lý do: Phục vụ sắp xếp theo thời gian hoặc giải quyết trùng giá.
   * Triển khai: Trả về trường timestamp.
   */
  public LocalDateTime getTimestamp() {
    return timestamp;
  }

  /**
   * Mục đích: Gán thời điểm đặt giá.
   * Lý do: Thiết lập mốc thời gian giao dịch.
   * Triển khai: Gán giá trị vào trường timestamp.
   */
  public void setTimestamp(LocalDateTime timestamp) {
    this.timestamp = timestamp;
  }
}
