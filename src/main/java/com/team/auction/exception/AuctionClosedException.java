package com.team.auction.exception;

/** Ném ra khi thao tác trên phiên đã đóng hoặc hết hạn. */
public class AuctionClosedException extends Exception {
  private static final long serialVersionUID = 1L;

  /** Tạo ngoại lệ với thông báo nguyên nhân. */
  public AuctionClosedException(String message) {
    super(message);
  }
}
