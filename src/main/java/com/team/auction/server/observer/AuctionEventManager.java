package com.team.auction.server.observer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.User;
import com.team.auction.model.observer.AuctionObserver;
import com.team.auction.protocol.Response;
import com.team.auction.server.ClientHandler;
import com.team.auction.service.UserManager;
import com.team.auction.util.AppLogger;

/**
 * Mục tiêu: Quản lý danh sách ClientHandler theo dõi từng phiên và đẩy sự kiện realtime.
 * Lý do: Tách biệt cơ chế broadcast Socket khỏi logic nghiệp vụ trong Service/Model.
 * Triển khai: lưu map auctionId -> Set<ClientHandler> và gửi Response.push(...) khi có sự kiện.
 */
public class AuctionEventManager implements AuctionObserver {

  private static final Logger log = AppLogger.get(AuctionEventManager.class); 
  public static final int DEFAULT_MAX_BIDS_PER_WINDOW = 30;
  public static final long DEFAULT_BID_WINDOW_MILLIS = 200L;

  private final int maxBidsPerWindow;
  private final long bidWindowNanos;
  private final MapSubscriptions subscriptions = new MapSubscriptions();
  private final Set<ClientHandler> activeClients = ConcurrentHashMap.newKeySet();
  private final ConcurrentHashMap<String, Object> broadcastLocks = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<String, BidBurstState> bidBurstStates = new ConcurrentHashMap<>();
  private final ScheduledExecutorService flushScheduler =
      Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "auction-bid-flush");
        t.setDaemon(true);
        return t;
      });


  /** Khởi tạo AuctionEventManager với ngưỡng chống nghẽn broadcast mặc định. */
  public AuctionEventManager() {
    this(DEFAULT_MAX_BIDS_PER_WINDOW, DEFAULT_BID_WINDOW_MILLIS);
  }


  /**
   * Mục tiêu: Khởi tạo AuctionEventManager với ngưỡng kiểm soát burst BID_PLACED tùy chỉnh.
   * Lý do: Cho phép kiểm thử và tinh chỉnh tần suất đẩy sự kiện khi Auto-Bid chạy liên tiếp.
   * Triển khai: Lưu giới hạn số gói mỗi cửa sổ thời gian và đổi windowMillis sang nano giây.
   */

  public AuctionEventManager(int maxBidsPerWindow, long windowMillis) {
    this.maxBidsPerWindow = Math.max(1, maxBidsPerWindow);
    this.bidWindowNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(10L, windowMillis));
  }

  /**
   * Mục tiêu: Đăng ký một ClientHandler nhận thông báo realtime của phiên đấu giá.
   * Lý do: Chỉ gửi push tới các Client đang mở màn hình theo dõi phiên tương ứng.
   * Triển khai: Thêm ClientHandler vào tập subscriber theo auctionId.
   */

  public void subscribe(String auctionId, ClientHandler client) {
    subscriptions.subscribe(auctionId, client);
  }

  /**
   * Mục tiêu: Hủy đăng ký nhận thông báo của một ClientHandler khỏi phiên đấu giá.
   * Lý do: Tránh gửi dư thừa dữ liệu khi người dùng rời khỏi phòng đấu giá.
   * Triển khai: Xóa ClientHandler khỏi tập subscriber theo auctionId.
   */

  public void unsubscribe(String auctionId, ClientHandler client) {
    subscriptions.unsubscribe(auctionId, client);
  }

  /**
   * Mục tiêu: Gỡ bỏ một ClientHandler khỏi toàn bộ các phiên đang theo dõi.
   * Lý do: Tránh rò rỉ bộ nhớ và lỗi gửi tin khi Client ngắt kết nối Socket.
   * Triển khai: Xóa ClientHandler khỏi mọi tập subscriber trong map.
   */

  public void unsubscribeAll(ClientHandler client) {
    subscriptions.unsubscribeAll(client);
  }


    /**
   * Mục tiêu: Ghi nhận một ClientHandler đang hoạt động trên Server.
   * Lý do: Hỗ trợ tìm và đẩy thông báo FORCE_LOGOUT khi tài khoản bị Admin khóa.
   * Triển khai: Thêm ClientHandler vào tập activeClients an toàn luồng.
   */
  public void registerClient(ClientHandler client) {
    if (client != null) {
      activeClients.add(client);
    }
  }


  /**
   * Mục tiêu: Gỡ bỏ ClientHandler khỏi danh sách kết nối đang hoạt động.
   * Lý do: Tránh giữ tham chiếu tới kết nối đã đóng.
   * Triển khai: Xóa ClientHandler khỏi tập activeClients.
   */
  public void unregisterClient(ClientHandler client) {
    if (client != null) {
      activeClients.remove(client);
    }
  }


  /**
   * Mục tiêu: Đẩy thông báo FORCE_LOGOUT, xóa Session và hủy theo dõi phiên cho user bị khóa.
   * Lý do: Đảm bảo user đang đăng nhập bị ngắt quyền ngay lập tức khi Admin thực hiện BAN_USER.
   * Triển khai: Duyệt activeClients khớp userId, gửi Response.push("FORCE_LOGOUT", ...), gọi logout() và unsubscribeAll().
   */
  public void forceLogoutUser(String userId, String reason) {
    if (userId == null || userId.isBlank()) {
      return;
    }
    String message = (reason != null && !reason.isBlank()) ? reason : "Tài khoản đã bị khóa";
    Response push = Response.push("FORCE_LOGOUT", message,
        Map.of("userId", userId, "reason", message));
    for (ClientHandler client : activeClients) {
      if (userId.equals(client.getSession().getUserId())) {
        try {
          client.send(push);
        } catch (Exception e) {
          log.warning(() -> "Lỗi gửi FORCE_LOGOUT tới client: " + e.getMessage());
        } finally {
          client.getSession().logout();
          unsubscribeAll(client);
        }
      }
    }
  }

  /**
   * Mục tiêu: Broadcast sự kiện BID_PLACED tới các Client đang theo dõi phiên.
   * Lý do: Cập nhật giá hiện tại, người dẫn đầu, lịch sử bid và biểu đồ realtime.
   * Triển khai: Đóng gói thông tin bid vào Map và gọi broadcast với Response.push("BID_PLACED", ...).
   */

  @Override
  public void onBidPlaced(Auction auction, BidTransaction bid) {
    if (auction == null || bid == null) {
      return; // Không có dữ liệu để broadcast
    }

    if (subscriptions.getSubscribers(auction.getId()).isEmpty()) {
      return; // Không có Client nào đang theo dõi phiên này
    }

    BigDecimal bidPrice = bid.getAmount() != null ? bid.getAmount() : auction.getCurrentPrice();
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("auctionId", auction.getId());
    data.put("bidId", bid.getId());
    data.put("bidderId", bid.getBidderId());
    data.put("bidderName", resolveUsername(bid.getBidderId()));
    data.put("amount", bidPrice);
    data.put("currentPrice", bidPrice);
    data.put("totalBids", auction.getTotalBids());
    data.put("bidTime", bid.getBidTime());
    broadcastBidPlaced(auction.getId(), Response.push("BID_PLACED", "Có lượt đặt giá mới", data));
  }

  /**
   * Mục tiêu: Broadcast sự kiện AUCTION_EXTENDED khi phiên được gia hạn Anti-Sniping.
   * Lý do: Giúp các Client đồng bộ lại đồng hồ đếm ngược ngay lập tức.
   * Triển khai: Đóng gói auctionId và newEndTime rồi gửi Response.push("AUCTION_EXTENDED", ...).
   */

  @Override
  public void onAuctionExtended(Auction auction, LocalDateTime newEndTime) {
    if (auction == null || newEndTime == null) {
      return; // Không có dữ liệu để broadcast
    }

    Map<String, Object> data = new LinkedHashMap<>();
    data.put("auctionId", auction.getId());
    data.put("newEndTime", newEndTime != null ? newEndTime : auction.getEndTime());
    broadcast(auction.getId(), Response.push("AUCTION_EXTENDED", "Phiên đấu giá đã được gia hạn", data));
  }

  /** Phát sự kiện phiên đấu giá đã kết thúc tới các Client đang theo dõi. */
  @Override
  public void onAuctionClosed(Auction auction) {
    if (auction == null) {
      return; // Không có dữ liệu để broadcast
    }

    String winnerId = auction.getCurrentWinnerId();
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("auctionId", auction.getId());
    data.put("status", auction.getStatus() != null ? auction.getStatus().name() : null);
    data.put("winnerId", winnerId);
    data.put("auctionPrice", auction.getCurrentPrice());
    data.put("winnerName", winnerId != null ? resolveUsername(winnerId) : null);
    broadcast(auction.getId(), Response.push("AUCTION_CLOSED", "Phiên đấu giá đã kết thúc", data));
  }

  private void broadcastBidPlaced(String auctionId, Response push) {
    if (auctionId == null || push == null) {
      return;
    }

    Object auctionLock = broadcastLocks.computeIfAbsent(auctionId, k -> new Object());
    BidBurstState state = bidBurstStates.computeIfAbsent(auctionId, k -> new BidBurstState());

    synchronized (auctionLock) {
      long now = System.nanoTime();
      if (now - state.windowStartNanos >= bidWindowNanos) {
        state.windowStartNanos = now;
        state.sentInWindow = 0;
      }

      if (state.sentInWindow < maxBidsPerWindow) {
        state.sentInWindow++;
        state.pendingLatest = null;
        sendToSubscribersLocked(auctionId, push);
      } else {
        // Đang trong chuỗi Auto-Bid liên tiếp: gộp gói và hẹn flush gói mới nhất
        state.pendingLatest = push;
        if (!state.flushScheduled) {
          state.flushScheduled = true;
          long delayMs = Math.max(10L, TimeUnit.NANOSECONDS.toMillis(bidWindowNanos));
          flushScheduler.schedule(() -> flushPendingBid(auctionId), delayMs, TimeUnit.MILLISECONDS);
        }
      }
    }
  }

  private void flushPendingBid(String auctionId) {
    Object auctionLock = broadcastLocks.get(auctionId);
    BidBurstState state = bidBurstStates.get(auctionId);
    if (auctionLock == null || state == null) {
      return;
    }

    synchronized (auctionLock) {
      state.flushScheduled = false;
      Response latest = state.pendingLatest;
      state.pendingLatest = null;
      if (latest != null) {
        state.windowStartNanos = System.nanoTime();
        state.sentInWindow = 1;
        sendToSubscribersLocked(auctionId, latest);
      }
    }
  }

  private void broadcast(String auctionId, Response push) {
    if (auctionId == null || push == null) {
      return; // Không có dữ liệu để broadcast
    }

    Object auctionLock = broadcastLocks.computeIfAbsent(auctionId, k -> new Object());
    BidBurstState state = bidBurstStates.get(auctionId);

    synchronized (auctionLock) {
      // Xả gói BID_PLACED đang gộp (nếu có) trước khi phát AUCTION_EXTENDED / AUCTION_CLOSED
      if (state != null && state.pendingLatest != null) {
        Response latest = state.pendingLatest;
        state.pendingLatest = null;
        sendToSubscribersLocked(auctionId, latest);
      }
      sendToSubscribersLocked(auctionId, push);
    }
  }

  private void sendToSubscribersLocked(String auctionId, Response push) {
    for (ClientHandler client : subscriptions.getSubscribers(auctionId)) {
      try {
        client.send(push);
      } catch (Exception e) {
        log.warning(() -> "Lỗi gửi push tới cho client phiên " + auctionId + ": " + e.getMessage());
      }
    }
  }

  private String resolveUsername(String userId) {
    if (userId == null) {
      return null;
    }

    return UserManager.getInstance().findById(userId).map(User::getUsername).orElse(userId);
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

    Set<ClientHandler> getSubscribers(String auctionId) {
      Set<ClientHandler> set = map.get(auctionId);
      return set != null ? set : Collections.emptySet();
    }
  }

  private static final class BidBurstState {
    long windowStartNanos = System.nanoTime();
    int sentInWindow = 0;
    Response pendingLatest = null;
    boolean flushScheduled = false;
  }
}
