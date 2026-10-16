package com.team.auction.observer;

/** Người nhận thông báo khi dữ liệu đấu giá thay đổi. */
public interface Observer {
  /** Xử lý một thông báo thay đổi. */
  void update(Object event);
}
