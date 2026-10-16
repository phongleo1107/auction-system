package com.team.auction.model;

/** Các trạng thái trong vòng đời của một phiên đấu giá. */
public enum AuctionStatus {
  OPEN,
  RUNNING,
  FINISHED,
  PAID,
  CANCELED
}
