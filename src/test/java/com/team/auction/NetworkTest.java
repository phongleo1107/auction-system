package com.team.auction;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.model.entity.Auction;
import com.team.auction.model.entity.BidTransaction;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.Role;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.protocol.ActionType;
import com.team.auction.protocol.Request;
import com.team.auction.protocol.Response;
import com.team.auction.protocol.ResponseStatus;
import com.team.auction.server.ClientHandler;
import com.team.auction.server.RequestRouter;
import com.team.auction.server.ServerMain;
import com.team.auction.server.Session;
import com.team.auction.server.command.AuthLevel;
import com.team.auction.server.observer.AuctionEventManager;
import com.team.auction.service.UserManager;
import com.team.auction.util.JsonHelper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử toàn bộ tầng mạng gồm JsonHelper, RequestRouter, AuctionEventManager và TCP Socket.
 * Lý do: Xác nhận giao thức NDJSON, phân quyền AuthLevel, broadcast đa Client và xử lý ngắt kết nối an toàn.
 * Triển khai: Kết hợp unit test với integration test chạy ServerMain thực tế trên cổng 0.
 */
class NetworkTest {

  @Test
  void testJsonHelperBigDecimalAndLocalDateTime() {
    String json = "{\"action\":\"PLACE_BID\",\"data\":{\"amount\":1500000.25},\"requestId\":\"r-1\"}";
    Request req = JsonHelper.fromJson(json, Request.class);
    assertEquals("PLACE_BID", req.getAction());
    assertEquals("r-1", req.getRequestId());
    Object amount = req.getData().get("amount");
    assertInstanceOf(BigDecimal.class, amount);
    assertEquals(0, new BigDecimal("1500000.25").compareTo((BigDecimal) amount));

    LocalDateTime now = LocalDateTime.of(2026, 12, 4, 10, 30, 0);
    String timeJson = JsonHelper.toJson(now);
    assertEquals(now, JsonHelper.fromJson(timeJson, LocalDateTime.class));
  }

  @Test
  void testRouterAuthLevelsAndErrors() {
    RequestRouter router = new RequestRouter();

    router.register(ActionType.PLACE_BID, AuthLevel.USER,
        (req, session) -> Response.success("PLACE_BID", "OK", null, req.getRequestId()));

    router.register(ActionType.BAN_USER, AuthLevel.ADMIN,
        (req, session) -> Response.success("BAN_USER", "BANNED", null, req.getRequestId()));

    router.register(ActionType.TOP_UP, AuthLevel.USER, (req, session) -> {
      throw new AuctionException("Số tiền nạp phải dương");

    });

    Session guest = new Session();
    Response unauth = router.route(new Request("PLACE_BID", Map.of(), "req-1"), guest);

    assertFalse(unauth.isSuccess());
    assertEquals(ResponseStatus.ERROR, unauth.getStatus());
    assertEquals("req-1", unauth.getRequestId());

    Session normalUser = new Session();
    normalUser.login("u1", "alice", Role.NORMAL);

    Response forbidden = router.route(new Request("BAN_USER", Map.of(), "req-2"), normalUser);

    assertFalse(forbidden.isSuccess());
    assertEquals("req-2", forbidden.getRequestId());

    Response userAllowed = router.route(new Request("PLACE_BID", Map.of(), "req-3"), normalUser);

    assertTrue(userAllowed.isSuccess());

    Response domainError = router.route(new Request("TOP_UP", Map.of(), "req-4"), normalUser);

    assertEquals(ResponseStatus.ERROR, domainError.getStatus());
    assertEquals("Số tiền nạp phải dương", domainError.getMessage());
    assertEquals("req-4", domainError.getRequestId());

    Session admin = new Session();
    admin.login("a1", "admin", Role.ADMIN);

    Response adminAllowed = router.route(new Request("BAN_USER", Map.of(), "req-5"), admin);

    assertTrue(adminAllowed.isSuccess());

    Response unknown = router.route(new Request("UNKNOWN_ACTION", Map.of(), "req-6"), admin);

    assertEquals(ResponseStatus.ERROR, unknown.getStatus());
    assertEquals("req-6", unknown.getRequestId());
  }

  @Test
  void testAuctionEventManagerBroadcastAndIsolation() {
    AuctionEventManager eventManager = new AuctionEventManager();
    CapturingClientHandler healthy = new CapturingClientHandler();
    FailingClientHandler broken = new FailingClientHandler();

    LocalDateTime now = LocalDateTime.now();
    Auction auction = new Auction("item-1", "seller-1",
        new BigDecimal("1000"), new BigDecimal("100"), now, now.plusMinutes(10));
    BidTransaction bid = new BidTransaction(auction.getId(), "bidder-1", new BigDecimal("1200"));

    eventManager.subscribe(auction.getId(), broken);
    eventManager.subscribe(auction.getId(), healthy);

    eventManager.onBidPlaced(auction, bid);
    eventManager.onAuctionExtended(auction, now.plusMinutes(11));
    eventManager.onAuctionClosed(auction);

    assertEquals(3, healthy.sent.size());
    assertEquals("BID_PLACED", healthy.sent.get(0).getAction());
    assertEquals(ResponseStatus.PUSH, healthy.sent.get(0).getStatus());
    assertEquals("AUCTION_EXTENDED", healthy.sent.get(1).getAction());
    assertEquals("AUCTION_CLOSED", healthy.sent.get(2).getAction());

    eventManager.unsubscribeAll(healthy);
    eventManager.onBidPlaced(auction, bid);
    assertEquals(3, healthy.sent.size());
  }

  @Test
  void testTcpEndToEndLoginAuthBroadcastAndDisconnect() throws Exception {
    AuctionEventManager eventManager = new AuctionEventManager();
    RequestRouter router = new RequestRouter();

    LocalDateTime now = LocalDateTime.now();
    Auction sampleAuction = new Auction("item-1", "seller-1",
        new BigDecimal("1000"), new BigDecimal("100"), now, now.plusMinutes(15));

    router.register(ActionType.LOGIN, AuthLevel.PUBLIC, (req, session) -> {
      String username = String.valueOf(req.getData().get("username"));
      Role role = "admin".equals(username) ? Role.ADMIN : Role.NORMAL;

      session.login("id-" + username, username, role);

      return Response.success("LOGIN", "Đăng nhập thành công",
          Map.of("username", username, "role", role.name()), req.getRequestId());
    });

    router.register(ActionType.PLACE_BID, AuthLevel.USER, (req, session) -> {
      BigDecimal amount = new BigDecimal(String.valueOf(req.getData().get("amount")));
      BidTransaction bid = new BidTransaction(sampleAuction.getId(), session.getUserId(), amount);

      eventManager.onBidPlaced(sampleAuction, bid);

      return Response.success("PLACE_BID", "Đặt giá thành công",
          Map.of("auctionId", sampleAuction.getId(), "amount", amount), req.getRequestId());
    });

    router.register(ActionType.BAN_USER, AuthLevel.ADMIN,
        (req, session) -> Response.success("BAN_USER", "Đã khóa tài khoản", null, req.getRequestId()));

    ServerMain server = new ServerMain();
    Thread serverThread = new Thread(() -> server.start(0, router, eventManager), "test-server");

    serverThread.setDaemon(true);
    serverThread.start();

    waitUntilRunning(server);
    int port = server.getBoundPort();

    try (TestTcpClient client1 = new TestTcpClient("127.0.0.1", port);
         TestTcpClient client2 = new TestTcpClient("127.0.0.1", port)) {

      // 1. PING cơ bản & JSON hỏng không làm đóng kết nối
      client1.send(new Request("PING", Map.of(), "p-1"));
      Response pong = client1.readResponse();

      assertTrue(pong.isSuccess());
      assertEquals("PONG", pong.getMessage());

      client1.sendRaw("{json bi hong");
      Response parseErr = client1.readResponse();
      assertEquals(ResponseStatus.ERROR, parseErr.getStatus());

      client1.send(new Request("PING", Map.of(), "p-2"));
      assertTrue(client1.readResponse().isSuccess());

      // 2. Chưa login không được PLACE_BID; login NORMAL vẫn bị chặn BAN_USER
      client1.send(new Request("PLACE_BID",
          Map.of("auctionId", sampleAuction.getId(), "amount", 1500), "b-unauth"));
      assertEquals(ResponseStatus.ERROR, client1.readResponse().getStatus());

      client1.send(new Request("LOGIN", Map.of("username", "bob"), "l-1"));
      assertTrue(client1.readResponse().isSuccess());

      client1.send(new Request("BAN_USER", Map.of("userId", "u2"), "adm-1"));
      assertEquals(ResponseStatus.ERROR, client1.readResponse().getStatus());

      // 3. Cả 2 Client WATCH_AUCTION và nhận broadcast BID_PLACED khi client1 đặt giá
      client1.send(new Request("WATCH_AUCTION", Map.of("auctionId", sampleAuction.getId()), "w-1"));
      assertTrue(client1.readResponse().isSuccess());
      client2.send(new Request("WATCH_AUCTION", Map.of("auctionId", sampleAuction.getId()), "w-2"));
      assertTrue(client2.readResponse().isSuccess());

      client1.send(new Request("PLACE_BID",
          Map.of("auctionId", sampleAuction.getId(), "amount", 1500), "b-1"));

      // client1 nhận 2 gói (1 PUSH BID_PLACED và 1 SUCCESS PLACE_BID)
      List<Response> c1Responses = new ArrayList<>();

      c1Responses.add(client1.readResponse());
      c1Responses.add(client1.readResponse());

      assertTrue(c1Responses.stream().anyMatch(
          r -> r.getStatus() == ResponseStatus.SUCCESS && "PLACE_BID".equals(r.getAction())));
      assertTrue(c1Responses.stream().anyMatch(
          r -> r.getStatus() == ResponseStatus.PUSH && "BID_PLACED".equals(r.getAction())));

      // client2 nhận PUSH BID_PLACED realtime
      Response c2Push = client2.readResponse();

      assertEquals(ResponseStatus.PUSH, c2Push.getStatus());
      assertEquals("BID_PLACED", c2Push.getAction());

      // 4. Đóng đột ngột client1 — Server không sập, client2 vẫn hoạt động và nhận PUSH
      client1.close();
      Thread.sleep(100);

      client2.send(new Request("PING", Map.of(), "p-after"));

      Response c2Pong = client2.readResponse();

      assertTrue(c2Pong.isSuccess());
      assertEquals("p-after", c2Pong.getRequestId());

      eventManager.onAuctionClosed(sampleAuction);

      Response closedPush = client2.readResponse();
      
      assertEquals(ResponseStatus.PUSH, closedPush.getStatus());
      assertEquals("AUCTION_CLOSED", closedPush.getAction());

    } finally {
      server.stop();
      serverThread.join(2000);

    }
  }

  private static void waitUntilRunning(ServerMain server) throws InterruptedException {
    long deadline = System.currentTimeMillis() + 5000;

    while (!server.isRunning() && System.currentTimeMillis() < deadline) {
      Thread.sleep(20);
    }

    assertTrue(server.isRunning(), "Server không khởi động kịp thời gian chờ");
  }

  private static final class CapturingClientHandler extends ClientHandler {
    private final List<Response> sent = new CopyOnWriteArrayList<>();

    CapturingClientHandler() {
      super(null, null, null);
    }

    @Override
    public synchronized void send(Response response) {
      sent.add(response);
    }
  }

  private static final class FailingClientHandler extends ClientHandler {
    FailingClientHandler() {
      super(null, null, null);
    }

    @Override
    public synchronized void send(Response response) {
      throw new RuntimeException("Giả lập lỗi gửi Socket");
    }
  }

  private static final class TestTcpClient implements AutoCloseable {
    private final Socket socket;
    private final PrintWriter out;
    private final BufferedReader in;

    TestTcpClient(String host, int port) throws IOException {
      this.socket = new Socket(host, port);
      this.socket.setSoTimeout(3000);
      this.out = new PrintWriter(
          new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
      this.in = new BufferedReader(
          new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    void send(Request request) {
      out.println(JsonHelper.toJson(request));
    }

    void sendRaw(String rawLine) {
      out.println(rawLine);
    }

    Response readResponse() throws IOException {
      String line = in.readLine();
      assertNotNull(line, "Kết nối bị đóng trước khi nhận phản hồi");
      return JsonHelper.fromJson(line, Response.class);
    }

    @Override
    public void close() throws IOException {
      socket.close();
    }
  }

  @Test
  void testBannedUserClearsSessionAndReceivesForceLogout() throws Exception {
    UserManager userManager = UserManager.getInstance();
    userManager.reset();
    User victim = userManager.register("victim", "123456", "victim@example.com", "Victim", Role.NORMAL);
    User admin = userManager.register("admintest", "123456", "admin@example.com", "Admin", Role.ADMIN);

    AuctionEventManager eventManager = new AuctionEventManager();
    RequestRouter router = new RequestRouter();

    ServerMain server = new ServerMain();
    Thread serverThread = new Thread(() -> server.start(0, router, eventManager), "test-ban-server");
    serverThread.setDaemon(true);
    serverThread.start();
    waitUntilRunning(server);
    int port = server.getBoundPort();

    try (TestTcpClient victimClient = new TestTcpClient("127.0.0.1", port);
         TestTcpClient adminClient = new TestTcpClient("127.0.0.1", port)) {

      // 1. Victim đăng nhập và theo dõi một phiên
      victimClient.send(new Request("LOGIN",
          Map.of("username", "victim", "password", "123456"), "v-login"));
      assertTrue(victimClient.readResponse().isSuccess());

      victimClient.send(new Request("WATCH_AUCTION", Map.of("auctionId", "auc-ban-1"), "v-watch"));
      assertTrue(victimClient.readResponse().isSuccess());

      // 2. Admin đăng nhập và khóa victim
      adminClient.send(new Request("LOGIN",
          Map.of("username", "admintest", "password", "123456"), "a-login"));
      assertTrue(adminClient.readResponse().isSuccess());

      adminClient.send(new Request("BAN_USER", Map.of("userId", victim.getId()), "a-ban"));
      assertTrue(adminClient.readResponse().isSuccess());

      // 3. Victim nhận PUSH FORCE_LOGOUT và không còn nhận push của phiên cũ
      Response forceLogout = victimClient.readResponse();
      assertEquals(ResponseStatus.PUSH, forceLogout.getStatus());
      assertEquals("FORCE_LOGOUT", forceLogout.getAction());

      // 4. Victim gửi request USER sau khi bị khóa -> bị từ chối vì Session đã bị xóa
      victimClient.send(new Request("GET_PROFILE", Map.of(), "v-profile"));
      Response afterBan = victimClient.readResponse();
      assertFalse(afterBan.isSuccess());
      assertEquals(ResponseStatus.ERROR, afterBan.getStatus());

      // 5. Trường hợp Session vẫn còn userId nhưng User trong UserManager đã bị BANNED
      Session staleSession = new Session();
      staleSession.login(victim.getId(), victim.getUsername(), Role.NORMAL);
      Response staleRes = router.route(new Request("GET_PROFILE", Map.of(), "v-stale"), staleSession);
      assertFalse(staleRes.isSuccess());
      assertEquals("Tài khoản đã bị khóa", staleRes.getMessage());
      assertFalse(staleSession.isAuthenticated());
    } finally {
      server.stop();
      serverThread.join(2000);
      userManager.reset();
    }
  }
  
  @Test
  void testOversizedNdjsonLineRejectedSafely() throws Exception {
    ServerMain server = new ServerMain();

    Thread serverThread = new Thread(
        () -> server.start(0, new RequestRouter(), new AuctionEventManager()), "test-limit-server");

    serverThread.setDaemon(true);
    serverThread.start();
    waitUntilRunning(server);
    int port = server.getBoundPort();

    try (TestTcpClient badClient = new TestTcpClient("127.0.0.1", port);
         TestTcpClient goodClient = new TestTcpClient("127.0.0.1", port)) {

      badClient.sendRaw("a".repeat(ClientHandler.MAX_LINE_LENGTH + 10));
      Response err = badClient.readResponse();
      assertEquals(ResponseStatus.ERROR, err.getStatus());

      // Server vẫn hoạt động bình thường cho client khác
      goodClient.send(new Request("PING", Map.of(), "ok-1"));
      Response pong = goodClient.readResponse();
      assertTrue(pong.isSuccess());
      assertEquals("PONG", pong.getMessage());
      
    } finally {
      server.stop();
      serverThread.join(2000);

    }
  }

    @Test
  void testServerRejectsWhenMaxClientsReachedAndRecoversAfterDisconnect() throws Exception {
    ServerMain server = new ServerMain();
    Thread serverThread = new Thread(
        () -> server.start(0, new RequestRouter(), new AuctionEventManager(), 2),
        "test-max-clients-server");
    serverThread.setDaemon(true);
    serverThread.start();
    waitUntilRunning(server);
    int port = server.getBoundPort();

    try (TestTcpClient client1 = new TestTcpClient("127.0.0.1", port);
         TestTcpClient client2 = new TestTcpClient("127.0.0.1", port)) {

      // Đảm bảo cả 2 client đã chiếm đủ 2 slot trong ThreadPoolExecutor
      client1.send(new Request("PING", Map.of(), "c1-ping"));
      assertTrue(client1.readResponse().isSuccess());
      client2.send(new Request("PING", Map.of(), "c2-ping"));
      assertTrue(client2.readResponse().isSuccess());

      // Client thứ 3 kết nối khi đã hết chỗ -> nhận ngay JSON ERROR SERVER_BUSY
      try (TestTcpClient client3 = new TestTcpClient("127.0.0.1", port)) {
        Response rejected = client3.readResponse();
        assertEquals(ResponseStatus.ERROR, rejected.getStatus());
        assertEquals("SERVER_BUSY", rejected.getAction());
      }

      // Đóng client1 để giải phóng 1 slot -> client mới kết nối và PING thành công
      client1.close();
      Thread.sleep(100);

      try (TestTcpClient client4 = new TestTcpClient("127.0.0.1", port)) {
        client4.send(new Request("PING", Map.of(), "c4-ping"));
        Response pong = client4.readResponse();
        assertTrue(pong.isSuccess());
        assertEquals("PONG", pong.getMessage());
      }
    } finally {
      server.stop();
      serverThread.join(2000);
    }
  }

  @Test
  @SuppressWarnings("unchecked")
  void testBidPlacedPushUsesBidAmountAndPreservesOrderAcrossClients() throws Exception {
    AuctionEventManager eventManager = new AuctionEventManager();
    CapturingClientHandler c1 = new CapturingClientHandler();
    CapturingClientHandler c2 = new CapturingClientHandler();

    LocalDateTime now = LocalDateTime.now();
    Auction auction = new Auction("item-order", "seller-1",
        new BigDecimal("1000"), new BigDecimal("100"), now, now.plusMinutes(10));

    eventManager.subscribe(auction.getId(), c1);
    eventManager.subscribe(auction.getId(), c2);

    // 1. Kiểm tra currentPrice trong PUSH luôn khớp bid.getAmount() thay vì giá lệch ngoài khóa
    BidTransaction singleBid = new BidTransaction(
        auction.getId(), "bidder-1", new BigDecimal("1500"));
    eventManager.onBidPlaced(auction, singleBid);

    assertEquals(1, c1.sent.size());
    Map<String, Object> firstData = (Map<String, Object>) c1.sent.get(0).getData();
    assertEquals(0, new BigDecimal("1500").compareTo((BigDecimal) firstData.get("amount")));
    assertEquals(0, new BigDecimal("1500").compareTo((BigDecimal) firstData.get("currentPrice")));

    c1.sent.clear();
    c2.sent.clear();

    // 2. Bắn 20 sự kiện đồng thời từ 4 luồng -> c1 và c2 phải nhận đúng cùng 1 thứ tự bidId
    int totalEvents = 20;
    ExecutorService pool = Executors.newFixedThreadPool(4);
    CountDownLatch startGate = new CountDownLatch(1);
    CountDownLatch doneGate = new CountDownLatch(totalEvents);

    for (int i = 1; i <= totalEvents; i++) {
      final BigDecimal price = BigDecimal.valueOf(2000L + i * 100L);
      pool.submit(() -> {
        try {
          startGate.await();
          BidTransaction bid = new BidTransaction(auction.getId(), "bidder-1", price);
          eventManager.onBidPlaced(auction, bid);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } finally {
          doneGate.countDown();
        }
      });
    }

    startGate.countDown();
    assertTrue(doneGate.await(5, TimeUnit.SECONDS));
    pool.shutdownNow();

    assertEquals(totalEvents, c1.sent.size());
    assertEquals(totalEvents, c2.sent.size());

    List<Object> c1BidIds = c1.sent.stream()
        .map(r -> ((Map<String, Object>) r.getData()).get("bidId"))
        .toList();
    List<Object> c2BidIds = c2.sent.stream()
        .map(r -> ((Map<String, Object>) r.getData()).get("bidId"))
        .toList();
    assertEquals(c1BidIds, c2BidIds);
  }  

    @Test
  @SuppressWarnings("unchecked")
  void testBidPlacedBurstCoalescingPreservesFinalPrice() {
    AuctionEventManager eventManager = new AuctionEventManager(5, 2000L);
    CapturingClientHandler client = new CapturingClientHandler();

    LocalDateTime now = LocalDateTime.now();
    Auction auction = new Auction("item-burst", "seller-1",
        new BigDecimal("1000"), new BigDecimal("100"), now, now.plusMinutes(10));
    eventManager.subscribe(auction.getId(), client);

    for (int i = 1; i <= 50; i++) {
      BidTransaction bid = new BidTransaction(
          auction.getId(), "bidder-1", BigDecimal.valueOf(1000L + i * 100L));
      eventManager.onBidPlaced(auction, bid);
    }

    // Chỉ 5 gói đầu trong cửa sổ được gửi ngay, 45 gói sau được gộp
    assertEquals(5, client.sent.size());

    // Khi phiên đóng, gói BID_PLACED mới nhất (6000) phải được xả ra trước AUCTION_CLOSED
    eventManager.onAuctionClosed(auction);
    assertEquals(7, client.sent.size());
    assertEquals("BID_PLACED", client.sent.get(5).getAction());
    assertEquals("AUCTION_CLOSED", client.sent.get(6).getAction());

    Map<String, Object> finalBidData = (Map<String, Object>) client.sent.get(5).getData();
    assertEquals(0, new BigDecimal("6000").compareTo((BigDecimal) finalBidData.get("currentPrice")));
  }

  @Test
  void testPayAndForfeitAuctionRoutesRequireUserAuth() {
    RequestRouter router = new RequestRouter();

    // 1. Chưa đăng nhập -> bị chặn bởi AuthLevel.USER
    Session guest = new Session();
    Response payGuest = router.route(
        new Request(ActionType.PAY_AUCTION.name(), Map.of("auctionId", "a-1"), "pay-guest"),
        guest);
    assertEquals(ResponseStatus.ERROR, payGuest.getStatus());
    assertTrue(payGuest.getMessage().contains("đăng nhập"));

    Response forfeitGuest = router.route(
        new Request(ActionType.FORFEIT_AUCTION.name(), Map.of("auctionId", "a-1"), "forfeit-guest"),
        guest);
    assertEquals(ResponseStatus.ERROR, forfeitGuest.getStatus());
    assertTrue(forfeitGuest.getMessage().contains("đăng nhập"));

    // 2. Đã đăng nhập USER -> đi qua lớp kiểm tra quyền vào đúng route đã đăng ký
    String suffix = String.valueOf(System.nanoTime());
    User activeUser = UserManager.getInstance().register(
        "paycheck_" + suffix, "secret123", "paycheck_" + suffix + "@test.com",
        "Pay Check", Role.NORMAL);
    Session userSession = new Session();
    userSession.login(activeUser.getId(), activeUser.getUsername(), activeUser.getRole());

    Response payUser = router.route(
        new Request(ActionType.PAY_AUCTION.name(), Map.of("auctionId", "a-1"), "pay-user"),
        userSession);
    assertEquals(ActionType.PAY_AUCTION.name(), payUser.getAction());
    assertFalse(payUser.getMessage().contains("đăng nhập"));
    assertTrue(payUser.getMessage().contains("Không tìm thấy phiên đấu giá"));

    Response forfeitUser = router.route(
        new Request(ActionType.FORFEIT_AUCTION.name(), Map.of("auctionId", "a-1"), "forfeit-user"),
        userSession);
    assertEquals(ActionType.FORFEIT_AUCTION.name(), forfeitUser.getAction());
    assertFalse(forfeitUser.getMessage().contains("đăng nhập"));
    assertTrue(forfeitUser.getMessage().contains("Không tìm thấy phiên đấu giá"));
  }

  @Test
  void testServerMainInitializesStorageAndRunsSafely() throws Exception {
    ServerMain server = new ServerMain();
    Thread serverThread = new Thread(
        () -> server.start(0, new RequestRouter(), new AuctionEventManager()),
        "test-server-storage-init");
    serverThread.start();

    try {
      waitUntilRunning(server);
      assertTrue(server.getBoundPort() > 0);

      // DataSeeder phải nạp được tài khoản admin mẫu khi ServerMain khởi động
      assertTrue(UserManager.getInstance().findAll().stream()
              .anyMatch(u -> "admin".equals(u.getUsername())),
          "DataSeeder phải nạp tài khoản admin mẫu khi ServerMain khởi động");

      // Kiểm tra trạng thái DB không gây crash và Server vẫn phản hồi PING bình thường
      server.isDatabaseConnected();
      try (TestTcpClient client = new TestTcpClient("127.0.0.1", server.getBoundPort())) {
        client.send(new Request("PING", Map.of(), "storage-ping"));
        Response pong = client.readResponse();
        assertTrue(pong.isSuccess());
        assertEquals("PONG", pong.getMessage());
      }
    } finally {
      server.stop();
      serverThread.join(2000);
    }
  }
    
}