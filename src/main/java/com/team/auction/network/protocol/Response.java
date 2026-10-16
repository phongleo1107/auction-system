package com.team.auction.network.protocol;

import java.io.Serializable;

/** Phản hồi từ server gửi về client. */
public class Response implements Serializable {
  private static final long serialVersionUID = 1L;
  private boolean success;
  private String message;

  /** Trả về trạng thái thành công. */
  public boolean isSuccess() {
    return success;
  }

  /** Cập nhật trạng thái thành công. */
  public void setSuccess(boolean success) {
    this.success = success;
  }

  /** Trả về thông báo. */
  public String getMessage() {
    return message;
  }

  /** Cập nhật thông báo. */
  public void setMessage(String message) {
    this.message = message;
  }
}
