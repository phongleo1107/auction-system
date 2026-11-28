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

  public Response createItem(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CREATE_ITEM");
  }

  public Response myItems(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý MY_ITEMS");
  }

  public Response listAuctions(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý LIST_AUCTIONS");
  }

  public Response getAuction(Request request) {
    throw new UnsupportedOperationException("TODO: Xử lý GET_AUCTION");
  }

  public Response createAuction(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CREATE_AUCTION");
  }

  public Response myAuctions(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý MY_AUCTIONS");
  }

  public Response closeMyAuction(Request request, Session session) {
    throw new UnsupportedOperationException("TODO: Xử lý CLOSE_MY_AUCTION");
  }
}
