package com.team.auction.exception;

/** Ném ra khi đăng nhập sai hoặc người dùng không đủ quyền. */
public class AuthenticationException extends Exception {
  private static final long serialVersionUID = 1L;

  /** Tạo ngoại lệ với thông báo nguyên nhân. */
  public AuthenticationException(String message) {
    super(message);
  }
}
