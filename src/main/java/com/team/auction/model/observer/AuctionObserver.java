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

  /** Xử lý sự kiện khi có lượt đặt giá mới hợp lệ trên phiên đấu giá. */
  void onBidPlaced(Auction auction, BidTransaction bid);

  /** Xử lý sự kiện khi thời gian kết thúc phiên đấu giá được gia hạn. */
  void onAuctionExtended(Auction auction, LocalDateTime newEndTime);

  /** Xử lý sự kiện khi phiên đấu giá kết thúc hoặc bị đóng. */
  void onAuctionClosed(Auction auction);
}
