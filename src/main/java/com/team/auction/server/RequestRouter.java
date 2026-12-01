package com.team.auction.server;

import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.command.AuthLevel;
import com.team.auction.server.command.CommandHandler;
import java.util.EnumMap;
import java.util.Map;

/**
 * Mục tiêu: Định tuyến JSON Request từ ClientHandler tới đúng Controller và kiểm tra AuthLevel.
 * Lý do: Tập trung hóa điều phối action và phân quyền tại một điểm duy nhất.
 * Triển khai: TODO đăng ký đầy đủ ActionType với AuthLevel và CommandHandler tương ứng.
 */
public class RequestRouter {

  private record Route(AuthLevel level, CommandHandler handler) {}

  private final Map<ActionType, Route> routes = new EnumMap<>(ActionType.class);

  /** Khởi tạo RequestRouter và đăng ký các tuyến mặc định. */
  public RequestRouter() {
    registerDefaultRoutes();
  }

  /** Đăng ký các ActionType mặc định cùng quyền truy cập tương ứng. */
  private void registerDefaultRoutes() {
    register(ActionType.PING, AuthLevel.PUBLIC,
        (req, session) -> Response.success("PING", "PONG", null, req.getRequestId()));
    // TODO: Đăng ký các ActionType còn lại vào UserController, AuctionController, BidController, AdminController.
  }

  /** Đăng ký một ActionType với mức quyền và CommandHandler xử lý. */
  public void register(ActionType action, AuthLevel level, CommandHandler handler) {
    routes.put(action, new Route(level, handler));
  }

  /** Kiểm tra action, xác thực quyền theo Session và điều phối tới handler tương ứng. */
  public Response route(Request request, Session session) {
    if (request == null || request.getAction() == null) {
      return Response.error("UNKNOWN", "Request không hợp lệ", null);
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
    if (route.level() == AuthLevel.USER && !session.isAuthenticated()) {
      return Response.error(action.name(), "Chưa đăng nhập", request.getRequestId());
    }
    if (route.level() == AuthLevel.ADMIN && (!session.isAuthenticated() || !session.isAdmin())) {
      return Response.error(action.name(), "Yêu cầu quyền quản trị viên", request.getRequestId());
    }
    try {
      return route.handler().handle(request, session);
    } catch (Exception e) {
      return Response.error(action.name(), e.getMessage(), request.getRequestId());
    }
  }
}
