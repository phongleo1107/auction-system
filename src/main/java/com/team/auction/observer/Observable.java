package com.team.auction.observer;

/** Nguồn phát thông báo cho các observer. */
public interface Observable {
  /** Đăng ký observer. */
  void addObserver(Observer observer);

  /** Hủy đăng ký observer. */
  void removeObserver(Observer observer);

  /** Phát thông báo đến các observer. */
  void notifyObservers(Object event);
}
