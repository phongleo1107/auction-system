package com.team.auction.protocol;

/**
 * Mục tiêu: Định nghĩa tập hợp các hành động giao tiếp giữa Client và Server.
 * Lý do: Chuẩn hóa tên action trong Request/Response JSON và định tuyến tại RequestRouter.
 * Triển khai: Liệt kê các hằng số enum cho từng chức năng hệ thống.
 */
public enum ActionType {
  PING,
  LOGIN,
  REGISTER,
  LOGOUT,
  GET_PROFILE,
  UPDATE_PASSWORD,
  TOP_UP,
  CREATE_ITEM,
  UPDATE_ITEM,
  MY_ITEMS,
  LIST_AUCTIONS,
  GET_AUCTION,
  CREATE_AUCTION,
  MY_AUCTIONS,
  CLOSE_MY_AUCTION,
  PAY_AUCTION,
  FORFEIT_AUCTION,
  BID_HISTORY,
  PLACE_BID,
  SET_AUTO_BID,
  CANCEL_AUTO_BID,
  WATCH_AUCTION,
  UNWATCH_AUCTION,
  LIST_USERS,
  BAN_USER,
  UNBAN_USER,
  ADMIN_CLOSE_AUCTION,
  FORCE_LOGOUT
}
