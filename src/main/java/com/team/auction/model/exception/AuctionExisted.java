package com.team.auction.model.exception;

/**
 * Mục tiêu: Báo lỗi khi tạo phiên đấu giá bị trùng mã định danh.
 * Lý do: Đảm bảo mỗi phiên đấu giá có một ID duy nhất trong hệ thống.
 * Triển khai: Kế thừa AuctionException.
 */
public class AuctionExisted extends AuctionException {

  private static final long serialVersionUID = 1L;

  /** Khởi tạo ngoại lệ trùng phiên đấu giá với thông điệp lỗi. */
  public AuctionExisted(String message) {
    super(message);
  }
}
