package com.team.auction.network.protocol;

import java.io.Serializable;

/** Yêu cầu từ client gửi đến server. */
public class Request implements Serializable {
  private static final long serialVersionUID = 1L;
  private String action;

  /** Trả về tên hành động. */
  public String getAction() {
    return action;
  }

  /** Cập nhật tên hành động. */
  public void setAction(String action) {
    this.action = action;
  }
}
