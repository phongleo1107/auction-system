package com.team.auction.server.command;

import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.Session;

/**
 * Mục tiêu: Giao diện Command Pattern cho từng hành động được đăng ký trên RequestRouter.
 * Lý do: Chuẩn hóa cách xử lý Request kèm theo Session của kết nối hiện tại.
 * Triển khai: Functional interface nhận Request và Session, trả về Response.
 */
@FunctionalInterface
public interface CommandHandler {

  /** Xử lý yêu cầu từ Client trong ngữ cảnh phiên làm việc và trả về phản hồi. */
  Response handle(Request request, Session session);
}
