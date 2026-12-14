package com.team.auction.controller;

import com.team.auction.model.entity.AutoBid;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Mục tiêu: Điều phối các yêu cầu đặt giá và theo dõi lịch sử bid.
 * Lý do: Chuyển dữ liệu từ JSON Request sang BidManager.
 * Triển khai: Xử lý PLACE_BID, SET_AUTO_BID, CANCEL_AUTO_BID và BID_HISTORY.
 */
public class BidController {

  private final BidManager bidManager;
  private final AuctionManager auctionManager;
  private final UserManager userManager;

  /** Khởi tạo BidController dùng các thể hiện Singleton mặc định. */
  public BidController() {
    this(BidManager.getInstance(), AuctionManager.getInstance(), UserManager.getInstance());
  }

  /** Khởi tạo BidController với các Manager tùy chỉnh phục vụ kiểm thử. */
  public BidController(BidManager bidManager, AuctionManager auctionManager,
      UserManager userManager) {
    this.bidManager = bidManager;
    this.auctionManager = auctionManager;
    this.userManager = userManager;
  }

  /** Xử lý yêu cầu đặt giá thủ công cho một phiên đấu giá. */
  public Response placeBid(Request request, Session session) {
    String action = ActionType.PLACE_BID.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String bidderId = ControllerHelper.requireAuthenticatedUserId(session);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      BigDecimal amount = ControllerHelper.getRequiredBigDecimal(data, "amount", "amount");
      BidTransaction bid = bidManager.placeBid(auctionId, bidderId, amount);
      Map<String, Object> payload = ControllerHelper.toBidMap(bid, userManager);
      if (auctionManager != null) {
        auctionManager.findById(auctionId).ifPresent(auction -> {
          payload.put("currentPrice", auction.getCurrentPrice());
          payload.put("totalBids", auction.getTotalBids());
        });
      }
      return Response.success(action, "Đặt giá thành công", payload, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu thiết lập hoặc cập nhật đặt giá tự động (hỗ trợ bước nhảy step tùy chọn). */
  public Response setAutoBid(Request request, Session session) {
    String action = ActionType.SET_AUTO_BID.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String bidderId = ControllerHelper.requireAuthenticatedUserId(session);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      BigDecimal maxAmount = ControllerHelper.getRequiredBigDecimal(data, "maxAmount", "maxAmount");
      BigDecimal step = ControllerHelper.getOptionalBigDecimal(data, "step");
      AutoBid autoBid = (step != null)
          ? bidManager.setAutoBid(auctionId, bidderId, maxAmount, step)
          : bidManager.setAutoBid(auctionId, bidderId, maxAmount);
      Map<String, Object> payload = ControllerHelper.toAutoBidMap(autoBid);
      if (step != null) {
        payload.put("step", step);
      }
      return Response.success(action, "Thiết lập đặt giá tự động thành công",
          payload, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu hủy cấu hình đặt giá tự động. */
  public Response cancelAutoBid(Request request, Session session) {
    String action = ActionType.CANCEL_AUTO_BID.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      String bidderId = ControllerHelper.requireAuthenticatedUserId(session);
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      bidManager.cancelAutoBid(auctionId, bidderId);
      return Response.success(action, "Hủy đặt giá tự động thành công",
          Map.of("auctionId", auctionId), requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }

  /** Xử lý yêu cầu truy vấn lịch sử đặt giá của một phiên. */
  public Response bidHistory(Request request) {
    String action = ActionType.BID_HISTORY.name();
    String requestId = ControllerHelper.requestId(request);
    try {
      Map<String, Object> data = ControllerHelper.dataOf(request);
      String auctionId = ControllerHelper.getRequiredString(data, "auctionId", "auctionId");
      List<Map<String, Object>> history = bidManager.getBidHistory(auctionId).stream()
          .map(b -> ControllerHelper.toBidMap(b, userManager))
          .toList();
      return Response.success(action, "Lấy lịch sử đặt giá thành công", history, requestId);
    } catch (Exception e) {
      return Response.error(action, ControllerHelper.errorMessage(e), requestId);
    }
  }
}
