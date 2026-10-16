package com.team.auction.exception;

/** Ném ra khi giá đặt không cao hơn giá hiện tại. */
public class InvalidBidException extends Exception {
  private static final long serialVersionUID = 1L;

  /** Tạo ngoại lệ với thông báo nguyên nhân. */
  public InvalidBidException(String message) {
    super(message);
  }
}
