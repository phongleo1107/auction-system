package com.team.auction.server;

import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.team.auction.controller.AdminController;
import com.team.auction.controller.AuctionController;
import com.team.auction.controller.BidController;
import com.team.auction.controller.UserController;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.command.AuthLevel;
import com.team.auction.server.command.CommandHandler;
import com.team.auction.server.observer.AuctionEventManager;
import com.team.auction.service.UserManager;
import com.team.auction.util.AppLogger;

/**
 * Mục tiêu: Định tuyến JSON Request từ ClientHandler tới đúng Controller và kiểm tra AuthLevel.
 * Lý do: Tập trung hóa điều phối action và phân quyền tại một điểm duy nhất.
 * Triển khai: Dùng EnumMap ánh xạ ActionType sang Route(AuthLevel, CommandHandler) và xử lý WATCH/UNWATCH.
 */
public class RequestRouter {

  private static final Logger log = AppLogger.get(RequestRouter.class); 

  private record Route(AuthLevel level, CommandHandler handler) {}

  private final Map<ActionType, Route> routes = new EnumMap<>(ActionType.class);
  private final UserController userController;
  private final AuctionController auctionController;
  private final BidController bidController;
  private final AdminController adminController;

  /**
   * Mục tiêu: Khởi tạo RequestRouter với các Controller mặc định.
   * Lý do: Phục vụ chạy Server thực tế và giữ tương thích với các kiểm thử hiện có.
   * Triển khai: Khởi tạo 4 Controller và đăng ký đầy đủ tuyến mặc định.
   */

  public RequestRouter() {
    this(new UserController(), new AuctionController(), new BidController(), new AdminController());
  }

  /**
   * Mục tiêu: Khởi tạo RequestRouter với các Controller được truyền từ bên ngoài.
   * Lý do: Hỗ trợ Dependency Injection giúp dễ mock Controller khi viết unit test.
   * Triển khai: Gán 4 Controller và gọi registerDefaultRoutes().
   */
  /** Đăng ký các ActionType mặc định cùng quyền truy cập tương ứng. */

  public RequestRouter(UserController userController, AuctionController auctionController,
      BidController bidController, AdminController adminController) {
    this.userController = userController;
    this.auctionController = auctionController;
    this.bidController = bidController;
    this.adminController = adminController;
    registerDefaultRoutes();
  }


  private void registerDefaultRoutes() {
    // System
    register(ActionType.PING, AuthLevel.PUBLIC,
        (req, session) -> Response.success("PING", "PONG", null, req.getRequestId())); // 
    // User
    register(ActionType.LOGIN, AuthLevel.PUBLIC, userController::login);
    register(ActionType.REGISTER, AuthLevel.PUBLIC, (req, session) -> userController.register(req));
    register(ActionType.LOGOUT, AuthLevel.USER, userController::logout);
    register(ActionType.GET_PROFILE, AuthLevel.USER, userController::getProfile);
    register(ActionType.UPDATE_PASSWORD, AuthLevel.USER, userController::updatePassword);
    register(ActionType.TOP_UP, AuthLevel.USER, userController::topUp);

    // Item & Auction
    register(ActionType.CREATE_ITEM, AuthLevel.USER, auctionController::createItem);
    register(ActionType.MY_ITEMS, AuthLevel.USER, auctionController::myItems);
    register(ActionType.LIST_AUCTIONS, AuthLevel.PUBLIC,
        (req, session) -> auctionController.listAuctions(req));
    register(ActionType.GET_AUCTION, AuthLevel.PUBLIC,
        (req, session) -> auctionController.getAuction(req));
    register(ActionType.CREATE_AUCTION, AuthLevel.USER, auctionController::createAuction);
    register(ActionType.MY_AUCTIONS, AuthLevel.USER, auctionController::myAuctions);
    register(ActionType.CLOSE_MY_AUCTION, AuthLevel.USER, auctionController::closeMyAuction);
        register(ActionType.PAY_AUCTION, AuthLevel.USER,
        (req, session) -> Response.error(ActionType.PAY_AUCTION.name(),
            "Chức năng thanh toán phiên đấu giá đang chờ tích hợp nghiệp vụ",
            req.getRequestId()));
    register(ActionType.FORFEIT_AUCTION, AuthLevel.USER,
        (req, session) -> Response.error(ActionType.FORFEIT_AUCTION.name(),
            "Chức năng từ bỏ nhận hàng đang chờ tích hợp nghiệp vụ",
            req.getRequestId()));

    // Bid
    register(ActionType.BID_HISTORY, AuthLevel.PUBLIC,
        (req, session) -> bidController.bidHistory(req));
    register(ActionType.PLACE_BID, AuthLevel.USER, bidController::placeBid);
    register(ActionType.SET_AUTO_BID, AuthLevel.USER, bidController::setAutoBid);
    register(ActionType.CANCEL_AUTO_BID, AuthLevel.USER, bidController::cancelAutoBid);

    // Admin
    register(ActionType.LIST_USERS, AuthLevel.ADMIN,
        (req, session) -> adminController.listUsers(req));
    register(ActionType.BAN_USER, AuthLevel.ADMIN,
        (req, session) -> adminController.banUser(req));
    register(ActionType.UNBAN_USER, AuthLevel.ADMIN,
        (req, session) -> adminController.unbanUser(req));
    register(ActionType.ADMIN_CLOSE_AUCTION, AuthLevel.ADMIN,
        (req, session) -> adminController.closeAuction(req));
  }

  /**
   * Mục tiêu: Đăng ký một ActionType với mức quyền và CommandHandler xử lý.
   * Lý do: Cho phép mở rộng hoặc ghi đè handler linh hoạt khi kiểm thử.
   * Triển khai: Lưu cặp AuthLevel và CommandHandler vào EnumMap routes.
   */
  public void register(ActionType action, AuthLevel level, CommandHandler handler) {
    routes.put(action, new Route(level, handler));
  }

  /**
   * Mục tiêu: Định tuyến Request gắn với một ClientHandler cụ thể, hỗ trợ WATCH/UNWATCH realtime.
   * Lý do: Các action theo dõi phiên cần tham chiếu ClientHandler để đăng ký vào AuctionEventManager.
   * Triển khai: Xử lý trực tiếp WATCH_AUCTION/UNWATCH_AUCTION, các action khác ủy quyền cho route(Request, Session).
   */

  public Response route(Request request, ClientHandler client, AuctionEventManager eventManager) {
    if (request == null || request.getAction() == null || request.getAction().isBlank()) {
      String reqId = request != null ? request.getRequestId() : null;
      return Response.error("UNKNOWN", "Request không hợp lệ", reqId);
    }

    ActionType action;

    try {
      action = ActionType.valueOf(request.getAction());

    } catch (IllegalArgumentException e) {
      return Response.error(request.getAction(), "Action không hỗ trợ: " + request.getAction(),
          request.getRequestId());
    }
    
    if (action == ActionType.WATCH_AUCTION) {
      return handleWatch(request, client, eventManager, true);
    }
    
    if (action == ActionType.UNWATCH_AUCTION) {
      return handleWatch(request, client, eventManager, false);
    }

    Session session = client != null ? client.getSession() : null;
    Response response = route(request, session);

    if (action == ActionType.BAN_USER && response != null && response.isSuccess()
        && eventManager != null) {
      String bannedUserId = extractBannedUserId(request, response);
      eventManager.forceLogoutUser(bannedUserId, "Tài khoản đã bị khóa");
    }
    return response;
  }

    /**
   * Mục tiêu: Kiểm tra action, xác thực quyền theo Session và điều phối tới handler tương ứng.
   * Lý do: Đảm bảo mọi yêu cầu trái phép hoặc ngoại lệ nghiệp vụ đều trả Response ERROR nhất quán.
   * Triển khai: Kiểm tra AuthLevel (USER/ADMIN), gọi CommandHandler và map AuctionException/Exception sang Response.error.
   */
  public Response route(Request request, Session session) {
    if (request == null || request.getAction() == null || request.getAction().isBlank()) {
      String reqId = request != null ? request.getRequestId() : null;
      return Response.error("UNKNOWN", "Request không hợp lệ", reqId);
    }
    ActionType action;
    try {
      action = ActionType.valueOf(request.getAction());

    } catch (IllegalArgumentException e) {
      return Response.error(request.getAction(), "Action không hỗ trợ: " + request.getAction(),
          request.getRequestId());
    }

    Route route = routes.get(action);
    if (route == null) {
      return Response.error(action.name(), "Action chưa được đăng ký: " + action.name(),
          request.getRequestId());
    }

    boolean authenticated = session != null && session.isAuthenticated();
    boolean admin = session != null && session.isAdmin();

    if (route.level() == AuthLevel.USER && !authenticated) {
      return Response.error(action.name(), "Chưa đăng nhập", request.getRequestId());
    }

    if (route.level() == AuthLevel.ADMIN && (!authenticated || !admin)) {
      return Response.error(action.name(), "Yêu cầu quyền quản trị viên", request.getRequestId());
    }

    if (route.level() != AuthLevel.PUBLIC && session != null && session.getUserId() != null) {
      User currentUser = UserManager.getInstance().findById(session.getUserId()).orElse(null);
      if (currentUser != null && currentUser.getStatus() == UserStatus.BANNED) {
        session.logout();
        return Response.error(action.name(), "Tài khoản đã bị khóa", request.getRequestId());
      }
    }

    try {
      return route.handler().handle(request, session);
    } catch (AuctionException e) {
      return Response.error(action.name(), e.getMessage(), request.getRequestId());
    } catch (Exception e) {
      log.log(Level.WARNING, "Lỗi xử lý action " + action.name() + ": " + e.getMessage(), e);
      String msg = (e.getMessage() != null && !e.getMessage().isBlank())
          ? e.getMessage()
          : "Lỗi hệ thống nội bộ";
      return Response.error(action.name(), msg, request.getRequestId());
    }
  }

  private Response handleWatch(Request request, ClientHandler client,
      AuctionEventManager eventManager, boolean subscribe) {
        
    String actionName = subscribe ? ActionType.WATCH_AUCTION.name() : ActionType.UNWATCH_AUCTION.name();
    Map<String, Object> data = request.getData();
    Object rawId = data != null ? data.get("auctionId") : null;

    if (rawId == null || rawId.toString().isBlank()) {
      return Response.error(actionName, "Thiếu auctionId", request.getRequestId());
    }

    String auctionId = rawId.toString().trim();

    if (eventManager != null && client != null) {
      if (subscribe) {
        eventManager.subscribe(auctionId, client);
      } else {
        eventManager.unsubscribe(auctionId, client);
      }
    }

    String message = subscribe ? "Đã theo dõi phiên đấu giá" : "Đã hủy theo dõi phiên đấu giá";
    return Response.success(actionName, message, Map.of("auctionId", auctionId),
        request.getRequestId());
  }

  private String extractBannedUserId(Request request, Response response) {
    if (request.getData() != null && request.getData().get("userId") != null) {
      return request.getData().get("userId").toString();
    }

    if (response.getData() instanceof Map<?, ?> map) {
      Object id = map.get("userId") != null ? map.get("userId") : map.get("id");
      return id != null ? id.toString() : null;
    }
  return null;
  }
}
