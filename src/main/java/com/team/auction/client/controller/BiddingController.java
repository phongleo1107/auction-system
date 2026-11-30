package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển màn hình Phòng đấu giá chi tiết (bidding.fxml).
 * Lý do: Hiển thị đếm ngược, đặt giá thủ công, Auto-Bid, lịch sử bid và LineChart realtime.
 * Triển khai: TODO gọi GET_AUCTION, BID_HISTORY, PLACE_BID, SET_AUTO_BID và lắng nghe PUSH event.
 */
public class BiddingController {

  /** Gửi yêu cầu đặt giá thủ công cho phiên đấu giá hiện tại. */
  @FXML
  public void handlePlaceBid() {
    throw new UnsupportedOperationException("TODO: Đặt giá thủ công qua ClientModel");
  }

  /** Gửi yêu cầu cài đặt đặt giá tự động cho phiên hiện tại. */
  @FXML
  public void handleSetAutoBid() {
    throw new UnsupportedOperationException("TODO: Cài đặt Auto-Bid qua ClientModel");
  }

  /** Điều hướng quay lại màn hình danh sách phiên đấu giá. */
  @FXML
  public void goBack() {
    throw new UnsupportedOperationException("TODO: Quay lại auction_list.fxml");
  }
}
