package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.enums.UserStatus;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.server.RequestRouter;
import com.team.auction.server.Session;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử khung xương cơ bản của Model và RequestRouter JSON.
 * Lý do: Xác nhận cấu trúc package mới biên dịch và chạy được luồng PING cơ bản.
 * Triển khai: Kiểm tra khởi tạo User với Role/UserStatus và định tuyến PING trên RequestRouter.
 */
class SkeletonTest {

  @Test
  void testUserDefaults() {
    User user = new User("toan", "hash", "salt", "toan@gmail.com", "Nguyễn Văn Toàn", Role.NORMAL);
    assertEquals(Role.NORMAL, user.getRole());
    assertEquals(UserStatus.ACTIVE, user.getStatus());
  }

  @Test
  void testRouterPing() {
    RequestRouter router = new RequestRouter();
    Response res = router.route(new Request("PING", Map.of(), "req-1"), new Session());
    assertTrue(res.isSuccess());
    assertEquals("PONG", res.getMessage());
  }
}
