package com.team.auction.client.controller;

import javafx.fxml.FXML;

/**
 * Mục tiêu: Điều khiển màn hình Phòng đấu giá chi tiết (bidding.fxml).
 * Lý do: Hiển thị đếm ngược, đặt giá thủ công, Auto-Bid, lịch sử bid và LineChart realtime.
 * Triển khai: TODO gọi GET_AUCTION, BID_HISTORY, PLACE_BID, SET_AUTO_BID và lắng nghe PUSH event.
 */
public class BiddingController {

  @FXML
  public void handlePlaceBid() {
    throw new UnsupportedOperationException("TODO: Đặt giá thủ công qua ClientModel");
  }

  @FXML
  public void handleSetAutoBid() {
    throw new UnsupportedOperationException("TODO: Cài đặt Auto-Bid qua ClientModel");
  }

  @FXML
  public void goBack() {
    throw new UnsupportedOperationException("TODO: Quay lại auction_list.fxml");
  }
}
