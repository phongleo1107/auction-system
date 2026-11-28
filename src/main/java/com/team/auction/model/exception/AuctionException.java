package com.team.auction.model.exception;

/**
 * Mục tiêu: Lớp ngoại lệ gốc cho toàn bộ lỗi nghiệp vụ đấu giá.
 * Lý do: Giúp Controller và RequestRouter bắt chung và map sang Response ERROR thống nhất.
 * Triển khai: Kế thừa RuntimeException và truyền thông điệp lỗi.
 */
public class AuctionException extends RuntimeException {

  public AuctionException(String message) {
    super(message);
  }
}
