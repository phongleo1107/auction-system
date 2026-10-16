package com.team.auction.service;

/** Singleton điều phối nghiệp vụ đấu giá. */
public final class AuctionManager {
  private static final AuctionManager INSTANCE = new AuctionManager();

  private AuctionManager() {}

  /** Trả về instance duy nhất của trình quản lý. */
  public static AuctionManager getInstance() {
    return INSTANCE;
  }

  /** Đặt giá cho một phiên đấu giá. */
  public void placeBid() {
    throw new UnsupportedOperationException("TODO");
  }
}
