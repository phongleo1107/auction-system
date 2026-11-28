package com.team.auction.controller;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;

/**
 * Mục tiêu: Điều phối các yêu cầu đặt giá và theo dõi lịch sử bid.
 * Lý do: Chuyển dữ liệu từ JSON Request sang BidManager.
 * Triển khai: TODO xử lý PLACE_BID, SET_AUTO_BID, CANCEL_AUTO_BID và BID_HISTORY.
 */
public class BidController {

  public Response placeBid(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý PLACE_BID");
  }

  public Response setAutoBid(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý SET_AUTO_BID");
  }

  public Response cancelAutoBid(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CANCEL_AUTO_BID");
  }

  public Response bidHistory(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý BID_HISTORY");
  }
}
