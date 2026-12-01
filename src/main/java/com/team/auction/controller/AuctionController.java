package com.team.auction.controller;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;

/**
 * Mục tiêu: Điều phối các yêu cầu quản lý sản phẩm và phiên đấu giá.
 * Lý do: Làm lớp adapter mỏng giữa RequestRouter và ItemManager/AuctionManager.
 * Triển khai: TODO xử lý CREATE_ITEM, MY_ITEMS, LIST_AUCTIONS, GET_AUCTION, CREATE_AUCTION, MY_AUCTIONS, CLOSE_MY_AUCTION.
 */
public class AuctionController {

  /** Xử lý yêu cầu tạo mới sản phẩm đấu giá. */
  public Response createItem(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CREATE_ITEM");
  }

  /** Xử lý yêu cầu lấy danh sách sản phẩm của người dùng hiện tại. */
  public Response myItems(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý MY_ITEMS");
  }

  /** Xử lý yêu cầu liệt kê và lọc danh sách phiên đấu giá. */
  public Response listAuctions(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý LIST_AUCTIONS");
  }

  /** Xử lý yêu cầu lấy thông tin chi tiết một phiên đấu giá. */
  public Response getAuction(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý GET_AUCTION");
  }

  /** Xử lý yêu cầu tạo mới phiên đấu giá. */
  public Response createAuction(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CREATE_AUCTION");
  }

  /** Xử lý yêu cầu lấy danh sách phiên đấu giá của người bán hiện tại. */
  public Response myAuctions(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý MY_AUCTIONS");
  }

  /** Xử lý yêu cầu đóng phiên đấu giá thuộc sở hữu của người bán hiện tại. */
  public Response closeMyAuction(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CLOSE_MY_AUCTION");
  }
}
