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

  /** Xử lý yêu cầu đặt giá thủ công cho một phiên đấu giá. */
  public Response placeBid(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý PLACE_BID");
  }

  /** Xử lý yêu cầu thiết lập hoặc cập nhật đặt giá tự động. */
  public Response setAutoBid(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý SET_AUTO_BID");
  }

  /** Xử lý yêu cầu hủy cấu hình đặt giá tự động. */
  public Response cancelAutoBid(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CANCEL_AUTO_BID");
  }

  /** Xử lý yêu cầu truy vấn lịch sử đặt giá của một phiên. */
  public Response bidHistory(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý BID_HISTORY");
  }
}
