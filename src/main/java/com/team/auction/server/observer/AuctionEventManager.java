package com.team.auction.server.observer;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.server.ClientHandler;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mục tiêu: Quản lý danh sách ClientHandler theo dõi từng phiên và đẩy sự kiện realtime.
 * Lý do: Tách biệt cơ chế broadcast Socket khỏi logic nghiệp vụ trong Service/Model.
 * Triển khai: TODO lưu map auctionId -> Set<ClientHandler> và gửi Response.push(...) khi có sự kiện.
 */
public class AuctionEventManager implements AuctionObserver {

  private final MapSubscriptions subscriptions = new MapSubscriptions();

  /** Đăng ký ClientHandler theo dõi sự kiện của một phiên đấu giá. */
  public void subscribe(String auctionId, ClientHandler client) {
    subscriptions.subscribe(auctionId, client);
  }

  /** Hủy đăng ký theo dõi của ClientHandler khỏi một phiên đấu giá. */
  public void unsubscribe(String auctionId, ClientHandler client) {
    subscriptions.unsubscribe(auctionId, client);
  }

  /** Hủy đăng ký của ClientHandler khỏi tất cả phiên đấu giá đang theo dõi. */
  public void unsubscribeAll(ClientHandler client) {
    subscriptions.unsubscribeAll(client);
  }

  /** Phát sự kiện có lượt trả giá mới tới các Client đang theo dõi phiên. */
  @Override
  public void onBidPlaced(Auction auction, BidTransaction bid) {
    throw new UnsupportedOperationException("TODO: Broadcast sự kiện BID_PLACED tới các Client đang xem");
  }

  /** Phát sự kiện phiên đấu giá được gia hạn thời gian tới các Client đang theo dõi. */
  @Override
  public void onAuctionExtended(Auction auction, LocalDateTime newEndTime) {
    throw new UnsupportedOperationException("TODO: Broadcast sự kiện AUCTION_EXTENDED");
  }

  /** Phát sự kiện phiên đấu giá đã kết thúc tới các Client đang theo dõi. */
  @Override
  public void onAuctionClosed(Auction auction) {
    throw new UnsupportedOperationException("TODO: Broadcast sự kiện AUCTION_CLOSED");
  }

  private static final class MapSubscriptions {
    private final ConcurrentHashMap<String, Set<ClientHandler>> map = new ConcurrentHashMap<>();

    /** Thêm ClientHandler vào tập người theo dõi của auctionId. */
    void subscribe(String auctionId, ClientHandler client) {
      if (auctionId != null && client != null) {
        map.computeIfAbsent(auctionId, k -> ConcurrentHashMap.newKeySet()).add(client);
      }
    }

    /** Xóa ClientHandler khỏi tập người theo dõi của auctionId. */
    void unsubscribe(String auctionId, ClientHandler client) {
      Set<ClientHandler> set = map.get(auctionId);
      if (set != null) {
        set.remove(client);
      }
    }

    /** Xóa ClientHandler khỏi mọi tập người theo dõi trong bản đồ. */
    void unsubscribeAll(ClientHandler client) {
      map.values().forEach(set -> set.remove(client));
    }
  }
}
