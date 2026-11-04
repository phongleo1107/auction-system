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

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính của BidTransaction theo PRD
  // Gợi ý:
  // - id: String (Mã định danh giao dịch đặt giá)
  // - auctionId: String (Mã phiên đấu giá tương ứng)
  // - bidderId: String (Mã người tham gia đặt giá)
  // - amount: double (Số tiền đặt giá)
  // - timestamp: LocalDateTime (Thời điểm đặt giá)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo lượt đặt giá mặc định.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gán timestamp = LocalDateTime.now().
   */
  public BidTransaction() {
    // TODO: Sinh viên tự gán timestamp = LocalDateTime.now()
  }

  /**
   * Mục đích: Khởi tạo lượt đặt giá với thông tin đầy đủ.
   * Lý do: Ghi nhận giao dịch đặt giá mới từ Bidder vào phiên.
   * Triển khai: Gán id, auctionId, bidderId, amount và timestamp.
   */
  public BidTransaction(String id, String auctionId, String bidderId, double amount,
                        LocalDateTime timestamp) {
    // TODO: Sinh viên tự gán các thuộc tính id, auctionId, bidderId, amount, timestamp
  }

  /**
   * Mục đích: Lấy mã lượt đặt giá.
   * Lý do: Phân biệt các giao dịch đặt giá khác nhau.
   * Triển khai: Trả về trường id.
   */
  public String getId() {
    // TODO: Sinh viên trả về trường id sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getId()");
  }

  /**
   * Mục đích: Gán mã lượt đặt giá.
   * Lý do: Thiết lập id khi tạo giao dịch mới.
   * Triển khai: Gán giá trị vào trường id.
   */
  public void setId(String id) {
    // TODO: Sinh viên gán giá trị cho trường id sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setId()");
  }

  /**
   * Mục đích: Lấy mã phiên đấu giá tương ứng.
   * Lý do: Xác định lượt đặt giá thuộc về phiên nào.
   * Triển khai: Trả về trường auctionId.
   */
  public String getAuctionId() {
    // TODO: Sinh viên trả về trường auctionId sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getAuctionId()");
  }

  /**
   * Mục đích: Gán mã phiên đấu giá.
   * Lý do: Liên kết lượt đặt giá với phiên.
   * Triển khai: Gán giá trị vào trường auctionId.
   */
  public void setAuctionId(String auctionId) {
    // TODO: Sinh viên gán giá trị cho trường auctionId sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setAuctionId()");
  }

  /**
   * Mục đích: Lấy mã người đặt giá.
   * Lý do: Xác định ai là người đưa ra mức giá này.
   * Triển khai: Trả về trường bidderId.
   */
  public String getBidderId() {
    // TODO: Sinh viên trả về trường bidderId sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getBidderId()");
  }

  /**
   * Mục đích: Gán mã người đặt giá.
   * Lý do: Gắn thông tin người dùng với giao dịch.
   * Triển khai: Gán giá trị vào trường bidderId.
   */
  public void setBidderId(String bidderId) {
    // TODO: Sinh viên gán giá trị cho trường bidderId sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setBidderId()");
  }

  /**
   * Mục đích: Lấy số tiền đặt giá.
   * Lý do: So sánh với giá hiện tại của phiên.
   * Triển khai: Trả về trường amount.
   */
  public double getAmount() {
    // TODO: Sinh viên trả về trường amount sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getAmount()");
  }

  /**
   * Mục đích: Gán số tiền đặt giá.
   * Lý do: Cập nhật mức giá được đặt.
   * Triển khai: Gán giá trị vào trường amount.
   */
  public void setAmount(double amount) {
    // TODO: Sinh viên gán giá trị cho trường amount sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setAmount()");
  }

  /**
   * Mục đích: Lấy thời điểm đặt giá.
   * Lý do: Phục vụ sắp xếp theo thời gian hoặc giải quyết trùng giá.
   * Triển khai: Trả về trường timestamp.
   */
  public LocalDateTime getTimestamp() {
    // TODO: Sinh viên trả về trường timestamp sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getTimestamp()");
  }

  /**
   * Mục đích: Gán thời điểm đặt giá.
   * Lý do: Thiết lập mốc thời gian giao dịch.
   * Triển khai: Gán giá trị vào trường timestamp.
   */
  public void setTimestamp(LocalDateTime timestamp) {
    // TODO: Sinh viên gán giá trị cho trường timestamp sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setTimestamp()");
  }
}
