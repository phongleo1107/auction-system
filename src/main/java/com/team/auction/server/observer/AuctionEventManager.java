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

  public void subscribe(String auctionId, ClientHandler client) {
    subscriptions.subscribe(auctionId, client);
  }

  public void unsubscribe(String auctionId, ClientHandler client) {
    subscriptions.unsubscribe(auctionId, client);
  }

  public void unsubscribeAll(ClientHandler client) {
    subscriptions.unsubscribeAll(client);
  }

  @Override
  public void onBidPlaced(Auction auction, BidTransaction bid) {
    throw new UnsupportedOperationException("TODO: Broadcast sự kiện BID_PLACED tới các Client đang xem");
  }

  @Override
  public void onAuctionExtended(Auction auction, LocalDateTime newEndTime) {
    throw new UnsupportedOperationException("TODO: Broadcast sự kiện AUCTION_EXTENDED");
  }

  @Override
  public void onAuctionClosed(Auction auction) {
    throw new UnsupportedOperationException("TODO: Broadcast sự kiện AUCTION_CLOSED");
  }

  private static final class MapSubscriptions {
    private final ConcurrentHashMap<String, Set<ClientHandler>> map = new ConcurrentHashMap<>();

    void subscribe(String auctionId, ClientHandler client) {
      if (auctionId != null && client != null) {
        map.computeIfAbsent(auctionId, k -> ConcurrentHashMap.newKeySet()).add(client);
      }
    }

    void unsubscribe(String auctionId, ClientHandler client) {
      Set<ClientHandler> set = map.get(auctionId);
      if (set != null) {
        set.remove(client);
      }
    }

    void unsubscribeAll(ClientHandler client) {
      map.values().forEach(set -> set.remove(client));
    }
  }
}
