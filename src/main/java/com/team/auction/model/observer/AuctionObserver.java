package com.team.auction.model.observer;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import java.time.LocalDateTime;

/**
 * Mục tiêu: Định nghĩa giao diện Observer lắng nghe các biến động của phiên đấu giá.
 * Lý do: Tách biệt logic nghiệp vụ khỏi cơ chế đẩy thông báo realtime tới Client.
 * Triển khai: Khai báo các callback khi có bid mới, gia hạn phiên hoặc đóng phiên.
 */
public interface AuctionObserver {

  void onBidPlaced(Auction auction, BidTransaction bid);

  void onAuctionExtended(Auction auction, LocalDateTime newEndTime);

  void onAuctionClosed(Auction auction);
}
