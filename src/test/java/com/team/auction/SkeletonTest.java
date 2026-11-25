package com.team.auction;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.team.auction.dao.FileDAO;
import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.AuctionExisted;
import com.team.auction.exception.AuthenticationException;
import com.team.auction.exception.InvalidBidException;
import com.team.auction.exception.UserExisted;
import com.team.auction.exception.UserNotFoundException;
import com.team.auction.factory.ItemFactory;
import com.team.auction.model.Admin;
import com.team.auction.model.Art;
import com.team.auction.model.Auction;
import com.team.auction.model.AuctionStatus;
import com.team.auction.model.BidTransaction;
import com.team.auction.model.Bidder;
import com.team.auction.model.Electronics;
import com.team.auction.model.Item;
import com.team.auction.model.Seller;
import com.team.auction.model.User;
import com.team.auction.model.Vehicle;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.service.AuctionManager;

/**
 * Mục đích: Cung cấp bộ kiểm thử tự động cho các package chính của hệ thống.
 * Lý do: Xác nhận từng thành viên hoàn thiện đúng phần việc được phân công
 * trong TIEN_DO.md.
 * Triển khai: Sử dụng JUnit 5 để kiểm tra model, service, DAO và protocol.
 */
class SkeletonTest {

  /**
   * Mục đích: Cung cấp thư mục tạm riêng cho các kiểm thử FileDAO.
   * Lý do: Tránh ghi đè dữ liệu thật hoặc tạo file rác trong repository.
   * Triển khai: JUnit tự tạo thư mục trước test và dọn dẹp sau khi test hoàn tất.
   */
  @TempDir
  Path tempDir;

  /**
   * Mục đích: Đặt AuctionManager về trạng thái sạch trước mỗi test.
   * Lý do: Đảm bảo dữ liệu của test trước không ảnh hưởng đến test sau.
   * Triển khai: Gọi reset() trên Singleton AuctionManager và bỏ qua trường hợp
   * phương thức này chưa được triển khai.
   */
  @BeforeEach
  void setUp() {
    try {
      AuctionManager.getInstance().reset();
    } catch (UnsupportedOperationException ignored) {
      // Bỏ qua khi AuctionManager chưa được cài đặt xong
    }
  }
  /**
   * Mục đích: Kiểm tra tính kế thừa và đa hình của cây phân cấp User.
   * Lý do: Đảm bảo Bidder, Seller và Admin ghi đè đúng phương thức
   * getRoleName() theo vai trò.
   * Triển khai: Tạo các đối tượng con thông qua kiểu User và kiểm tra
   * tên vai trò trả về.
   */
  @Test
  void testUserInheritanceAndPolymorphism() {
    User bidder = new Bidder("u1", "toan", "123", "Nguyễn Văn Toàn");
    User seller = new Seller("u2", "phong", "456", "Lê Hải Phong");
    User admin = new Admin("u3", "hoanganh", "789", "Vũ Hoàng Anh");

    assertEquals("BIDDER", bidder.getRoleName());
    assertEquals("SELLER", seller.getRoleName());
    assertEquals("ADMIN", admin.getRoleName());
  }

  /**
   * Mục đích: Kiểm tra ItemFactory tạo đúng các loại Item và hỗ trợ đa hình.
   * Lý do: Đảm bảo chuỗi loại sản phẩm được ánh xạ đúng tới Electronics,
   * Art và Vehicle.
   * Triển khai: Tạo Item bằng factory, kiểm tra kiểu thực tế và giá trị
   * getItemType() của từng đối tượng.
   */
  @Test
  void testItemFactoryAndPolymorphism() {
    ItemFactory factory = new ItemFactory();
    Item elec = factory.createItem("ELECTRONICS", "e1", "Laptop Dell", "Core i7", 15000000.0);
    Item art = factory.createItem("ART", "a1", "Tranh Sơn Dầu", "Tranh phong cảnh", 5000000.0);
    Item veh = factory.createItem("VEHICLE", "v1", "Xe Wave Alpha", "Xe số 110cc", 18000000.0);

    assertTrue(elec instanceof Electronics);
    assertTrue(art instanceof Art);
    assertTrue(veh instanceof Vehicle);

    assertEquals("ELECTRONICS", elec.getItemType());
    assertEquals("ART", art.getItemType());
    assertEquals("VEHICLE", veh.getItemType());
  }

  /**
   * Mục đích: Kiểm tra vòng đời đặt giá và các ngoại lệ nghiệp vụ của Auction.
   * Lý do: Đảm bảo chỉ phiên RUNNING mới nhận giá và giá mới phải lớn hơn
   * giá hiện tại.
   * Triển khai: Kiểm tra phiên chưa mở, giá không hợp lệ, giá hợp lệ,
   * người thắng hiện tại và lịch sử đặt giá.
   */
  @Test
  void testAuctionBiddingFlowAndExceptions() throws Exception {
    ItemFactory factory = new ItemFactory();
    Item phone = factory.createItem("ELECTRONICS", "p1", "iPhone 15", "Mới 99%", 20000000.0);
    Seller seller = new Seller("s1", "seller1", "pass", "Người Bán");
    Bidder bidder1 = new Bidder("b1", "bidder1", "pass", "Người Mua 1");
    Bidder bidder2 = new Bidder("b2", "bidder2", "pass", "Người Mua 2");

    Auction auction = new Auction("auc-01", phone, seller, LocalDateTime.now().plusHours(2));

    // Thử đặt giá khi phiên chưa RUNNING -> Bị ném AuctionClosedException
    assertThrows(AuctionClosedException.class, () -> auction.placeBid(bidder1, 21000000.0));

    // Mở phiên đấu giá
    auction.setStatus(AuctionStatus.RUNNING);

    // Đặt giá thấp hơn hoặc bằng giá khởi điểm -> Bị ném InvalidBidException
    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder1, 19000000.0));
    assertThrows(InvalidBidException.class, () -> auction.placeBid(bidder1, 20000000.0));

    // Đặt giá hợp lệ
    auction.placeBid(bidder1, 21000000.0);
    assertEquals(21000000.0, auction.getCurrentPrice());
    assertEquals(bidder1, auction.getCurrentWinner());
    assertEquals(1, auction.getBidHistory().size());

    // Người thứ hai trả giá cao hơn
    auction.placeBid(bidder2, 22500000.0);
    assertEquals(22500000.0, auction.getCurrentPrice());
    assertEquals(bidder2, auction.getCurrentWinner());
    assertEquals(2, auction.getBidHistory().size());
  }

  /**
   * Mục đích: Kiểm tra Singleton AuctionManager và nghiệp vụ đặt giá qua service.
   * Lý do: Đảm bảo user, auction được lưu trong bộ nhớ và chỉ Bidder được
   * phép đặt giá.
   * Triển khai: Đăng ký user, tạo auction, đặt giá qua manager và kiểm tra
   * AuthenticationException với Seller.
   */
  @Test
  void testAuctionManagerSingletonAndService() throws Exception {
    AuctionManager manager = AuctionManager.getInstance();
    Seller seller = new Seller("s1", "seller1", "123", "Người Bán");
    Bidder bidder = new Bidder("b1", "bidder1", "123", "Người Mua");

    manager.registerUser(seller);
    manager.registerUser(bidder);

    Item item = new ItemFactory().createItem("ART", "a1", "Tranh Cổ", "Thế kỷ 19", 1000000.0);
    Auction auction = new Auction("auc-10", item, seller, LocalDateTime.now().plusDays(1));
    auction.setStatus(AuctionStatus.RUNNING);
    manager.createAuction(auction);

    // Đặt giá qua manager
    manager.placeBid("auc-10", "bidder1", 1500000.0);

    Auction loaded = manager.getAuction("auc-10").orElseThrow(() -> new AssertionError("Không tìm thấy auc-10."));
    assertNotNull(loaded);
    assertEquals(1500000.0, loaded.getCurrentPrice());
    assertEquals("Người Mua", loaded.getCurrentWinner().getFullName());

    // Seller không được phép đặt giá -> AuthenticationException
    assertThrows(AuthenticationException.class, () -> manager.placeBid("auc-10", "seller1", 2000000.0));

    // Người dùng không tồn tại không được phép đặt giá
    assertThrows(UserNotFoundException.class, () -> manager.placeBid("auc-10", "unknown-user", 2000000.0));
  }

  /**
   * Mục đích: Kiểm tra khả năng lưu và đọc một đối tượng bằng FileDAO.
   * Lý do: Đảm bảo Java Serialization bảo toàn kiểu và dữ liệu của User.
   * Triển khai: Lưu Bidder vào file tạm, đọc lại và kiểm tra kiểu cùng
   * các thuộc tính chính.
   */
  @Test
  void testFileDAOSerialization() throws Exception {
    FileDAO dao = new FileDAO();
    String tempPath = System.getProperty("java.io.tmpdir") + File.separator + "test_auction.dat";

    Bidder bidder = new Bidder("b99", "testuser", "secret", "Nguyễn Thử Nghiệm");
    dao.save(tempPath, bidder);

    Object loaded = dao.load(tempPath);
    assertTrue(loaded instanceof Bidder);
    Bidder loadedBidder = (Bidder) loaded;
    assertEquals("testuser", loadedBidder.getUsername());
    assertEquals("Nguyễn Thử Nghiệm", loadedBidder.getFullName());

    new File(tempPath).delete();
  }

  /**
   * Mục đích: Kiểm tra đóng gói dữ liệu của Request và Response.
   * Lý do: Đảm bảo các gói tin protocol giữ đúng action, payload, trạng thái,
   * thông báo và dữ liệu.
   * Triển khai: Tạo Request và Response, sau đó kiểm tra các getter tương ứng.
   */
  @Test
  void testProtocolRequestResponse() {
    Request req = new Request("LOGIN", "user_credentials");
    assertEquals("LOGIN", req.getAction());
    assertEquals("user_credentials", req.getPayload());

    Response res = new Response(true, "Đăng nhập thành công", "token_or_role");
    assertTrue(res.isSuccess());
    assertEquals("Đăng nhập thành công", res.getMessage());
    assertEquals("token_or_role", res.getData());
  }

  /**
   * Mục đích: Kiểm tra FileDAO xử lý đúng các tham số đầu vào bị null.
   * Lý do: Đảm bảo save() và load() không chấp nhận đường dẫn hoặc dữ liệu
   * không hợp lệ.
   * Triển khai: Kiểm tra save(null, data), save(path, null) và load(null)
   * đều ném IllegalArgumentException.
   */
  @Test
  void testFileDAORejectsNullInput() {
    FileDAO dao = new FileDAO();

    assertThrows(
        IllegalArgumentException.class,
        () -> dao.save(null, new Bidder())
    );

    assertThrows(
        IllegalArgumentException.class,
        () -> dao.save(tempDir.resolve("user.dat").toString(), null)
    );

    assertThrows(
        IllegalArgumentException.class,
        () -> dao.load(null)
    );
  }

  /**
   * Mục đích: Kiểm tra FileDAO xử lý trường hợp tệp cần đọc không tồn tại.
   * Lý do: Đảm bảo hệ thống báo lỗi rõ ràng thay vì trả về dữ liệu rỗng.
   * Triển khai: Gọi load() với đường dẫn không tồn tại và kiểm tra
   * FileNotFoundException được ném ra.
   */
  @Test
  void testFileDAOLoadMissingFile() {
    FileDAO dao = new FileDAO();
    Path missingFile = tempDir.resolve("missing.dat");

    assertThrows(
        FileNotFoundException.class,
        () -> dao.load(missingFile.toString())
    );
  }

  /**
   * Mục đích: Kiểm tra FileDAO tự tạo thư mục cha khi lưu tệp.
   * Lý do: Cho phép lưu dữ liệu vào đường dẫn nhiều cấp chưa tồn tại.
   * Triển khai: Lưu một Bidder vào thư mục lồng nhau, kiểm tra tệp được tạo
   * và đọc lại đúng dữ liệu đã lưu.
   */
  @Test
  void testFileDAOCreatesMissingParentDirectories() throws Exception {
    FileDAO dao = new FileDAO();
    Path nestedFile = tempDir
        .resolve("data")
        .resolve("users")
        .resolve("bidder.dat");

    Bidder bidder = new Bidder(
        "b01",
        "bidder01",
        "secret",
        "Người Mua"
    );

    dao.save(nestedFile.toString(), bidder);

    assertTrue(Files.exists(nestedFile));

    Object loaded = dao.load(nestedFile.toString());
    assertTrue(loaded instanceof Bidder);

    Bidder loadedBidder = (Bidder) loaded;
    assertEquals("bidder01", loadedBidder.getUsername());
    assertEquals("Người Mua", loadedBidder.getFullName());
  }

  /**
   * Mục đích: Kiểm tra khả năng lưu và đọc toàn bộ object graph của Auction.
   * Lý do: Đảm bảo Auction cùng Item, Seller và các thuộc tính liên quan
   * đều được Java Serialization khôi phục chính xác.
   * Triển khai: Tạo Auction, lưu vào tệp, đọc lại và kiểm tra mã phiên,
   * sản phẩm, người bán, giá hiện tại và trạng thái phiên.
   */
  @Test
  void testFileDAOSerializesAuctionGraph() throws Exception {
    FileDAO dao = new FileDAO();
    Item item = new ItemFactory().createItem(
        "ART",
        "art01",
        "Tranh cổ",
        "Tranh sơn dầu",
        1_000_000.0
    );
    Seller seller = new Seller(
        "seller01",
        "seller01",
        "secret",
        "Người Bán"
    );
    Auction auction = new Auction(
        "auction01",
        item,
        seller,
        LocalDateTime.now().plusDays(1)
    );
    auction.setStatus(AuctionStatus.RUNNING);

    Path auctionFile = tempDir.resolve("auction.dat");
    dao.save(auctionFile.toString(), auction);

    Object loaded = dao.load(auctionFile.toString());
    assertTrue(loaded instanceof Auction);

    Auction loadedAuction = (Auction) loaded;
    assertEquals("auction01", loadedAuction.getId());
    assertEquals("art01", loadedAuction.getItem().getId());
    assertEquals("seller01", loadedAuction.getSeller().getId());
    assertEquals(1_000_000.0, loadedAuction.getCurrentPrice());
    assertEquals(AuctionStatus.RUNNING, loadedAuction.getStatus());
  }

  /**
   * Mục đích: Kiểm tra khả năng lưu và đọc danh sách các Auction.
   * Lý do: Đảm bảo FileDAO xử lý được collection chứa các đối tượng đấu giá.
   * Triển khai: Lưu List<Auction>, đọc lại, kiểm tra kích thước danh sách,
   * kiểu phần tử và mã phiên đấu giá.
   */

  @Test
  void testFileDAOSerializesAuctionList() throws Exception {
    FileDAO dao = new FileDAO();
    Item item = new ItemFactory().createItem(
        "ART",
        "art02",
        "Tác phẩm thứ hai",
        "Mô tả tác phẩm",
        2_000_000.0
    );
    Seller seller = new Seller(
        "seller02",
        "seller02",
        "secret",
        "Người Bán 2"
    );
    Auction auction = new Auction(
        "auction02",
        item,
        seller,
        LocalDateTime.now().plusDays(1)
    );
    
    List<Auction> auctions = List.of(auction);
    Path auctionListFile = tempDir.resolve("auction-list.dat");

    dao.save(auctionListFile.toString(), auctions);

    Object loaded = dao.load(auctionListFile.toString());
    assertTrue(loaded instanceof List<?>);

    List<?> loadedList = (List<?>) loaded;
    assertEquals(1, loadedList.size());
    assertTrue(loadedList.get(0) instanceof Auction);

    Auction loadedAuction = (Auction) loadedList.get(0);
    assertEquals("auction02", loadedAuction.getId());
    assertEquals("art02", loadedAuction.getItem().getId());
}


    /**
     * Mục đích: Kiểm tra xem đăng ký User hoặc Auction có bị trùng không.
     * Lý do: Tránh việc dữ liệu bị trùng lặp khi được khởi tạo.
     * Triển khai: Khởi tạo Seller (User) và Auction (Item, User) để thêm vào database 
     * xong khởi tạo lần 2 sử dụng assertThrows để trả về AuctionExisted và UserExisted.
     */

    @Test
    void duplicatedUserOrAuction() throws Exception {
        // Khởi tạo AuctionManager
        AuctionManager manager = AuctionManager.getInstance();
        
        // Khởi tạo Seller
        Seller seller = new Seller("u1", "phong", "456", "Lê Hải Phong");
        manager.registerUser(seller);

        // Khởi tạo Item
        Item item = new ItemFactory().createItem(
            "ART",
            "art01",
            "Tác phẩm thứ nhất",
            "Mô tả tác phẩm",
            2_000_000.0
        );

        // Khởi tạo Auction
        Auction auction = new Auction(
        "auction01", 
        item, 
        seller,
        LocalDateTime.now().plusDays(1)
        );
        manager.createAuction(auction);

        
        // Đăng ký User bị trùng
        // AuctionExisted.class để kiểm tra exception xảy ra có đúng kiểu/subtype tương thích.
        assertThrows(UserExisted.class, () -> manager.registerUser(seller));

        // Đăng ký Auction bị trùng
        assertThrows(AuctionExisted.class, () ->  manager.createAuction(auction));
    }


    /**
     * Mục đích: Bổ sung test nhiều luồng cùng đặt giá
     * Lý do: Kiểm tra không mất giao dịch và vẫn giữ đúng giá cao nhất
     * Triển khai: 
     */

    @Test
    void ConcurrentBidding() throws Exception {
        AuctionManager manager = AuctionManager.getInstance();

        // Tạo phiên đấu giá ở trạng thái RUNNING, giá khởi điểm thấp, danh sách Bidder đã được đăng ký
    
        Seller seller = new Seller("s1", "anh", "456", "Vũ Hoàng Anh");
        manager.registerUser(seller);

        List<Bidder> bidders = new ArrayList<>();
        
        for (int i = 0; i < 32; i++){
        Bidder bidder = new Bidder(
            "u" + (i+1),
            "bidder" + (i+1),
            "123",
            "fullName"
        );
        manager.registerUser(bidder);
        bidders.add(bidder);
        }

        Item item = new ItemFactory().createItem(
            "ART",
            "art01",
            "Tác phẩm thứ nhất",
            "Mô tả tác phẩm",
            100
        );

        Auction auction = new Auction(
        "auction01", 
        item, 
        seller,
        LocalDateTime.now().plusDays(1)
        );

        manager.createAuction(auction);
        auction.setStatus(AuctionStatus.RUNNING);
        
        // Tạo nhiều Thread cùng gọi AuctionManager.placeBid()
        // 32 luồng cho 32 Bidder
        int threadCount = 32;
        AtomicInteger successfulBids = new AtomicInteger(0);
        ConcurrentLinkedQueue<InvalidBidException> invalidBids =
            new ConcurrentLinkedQueue<>();
        ConcurrentLinkedQueue<Throwable> unexpectedExceptions =
            new ConcurrentLinkedQueue<>();

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        
        // CountDownLatch: Cơ chế đồng bộ luồng, cho phép chờ đến khi bộ đếm về 0.
        CountDownLatch readyLatch = new CountDownLatch(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threadCount);
        double startingBid = 110; 

        for (int i = 0; i < threadCount; i++) {
            // Effectively final: biến không khai báo final nhưng sau khi khởi tạo không bị thay đổi giá trị.
            // Lambda: tất cả biến local được capture từ bên ngoài phải là final hoặc effectively final.
            final int bidderIndex = i;
            executor.submit(() -> {
                try {
                    readyLatch.countDown();
                    startLatch.await();

                    // Thực hiện đặt giá
                    manager.placeBid("auction01", "bidder"+(bidderIndex + 1), startingBid + (bidderIndex * 10));
                    successfulBids.incrementAndGet();

                } catch (InvalidBidException e) {
                    invalidBids.add(e);
                } catch (InterruptedException | AuctionClosedException
                        | AuthenticationException | UserNotFoundException e) {
                    Thread.currentThread().interrupt();
                    unexpectedExceptions.add(e);
                } catch (Throwable e) {
                    unexpectedExceptions.add(e);
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        // Chờ tất cả threads sẵn sàng
        assertTrue(readyLatch.await(5, TimeUnit.SECONDS),
            "Không phải tất cả luồng đều sẵn sàng.");

        // Cho tất cả bắt đầu đồng thời
        startLatch.countDown();

        // Chờ tất cả hoàn thành
        assertTrue(doneLatch.await(5, TimeUnit.SECONDS),
            "Không phải tất cả luồng đều kết thúc.");

        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS),
            "Executor chưa kết thúc trong thời gian cho phép.");

        Auction updatedAuction = manager.getAuction("auction01")
            .orElseThrow(() -> new AssertionError("Không tìm thấy phiên đấu giá."));

        assertTrue(unexpectedExceptions.isEmpty(),
            "Có exception không mong đợi: " + unexpectedExceptions);

        // Kiểm tra số bid thành công khớp với bidHistory
        assertEquals(successfulBids.get(), updatedAuction.getBidHistory().size());

        // Kiểm tra giá cao nhất
        assertEquals(420.0, updatedAuction.getCurrentPrice());

        // Kiểm tra bidder nào thắng
        assertEquals(bidders.get(31), updatedAuction.getCurrentWinner());

        // Kiểm tra lịch sử bid luôn tăng nghiêm ngặt
        BidTransaction previous = null;
        for (BidTransaction transaction : updatedAuction.getBidHistory()) {
            if (previous != null) {
                assertTrue(transaction.getAmount() > previous.getAmount(),
                    "Lịch sử đặt giá không tăng nghiêm ngặt.");
            }
            previous = transaction;
        }
    }

    /**
     * Mục đích: Kiểm tra AuctionManager xác thực đúng Auction, User và quyền Bidder 
     * trước khi đặt giá.
     * Lý do: Kiểm tra tồn tại Auction, User và phải là Bidder thì mới được đặt giá. 
     * Triển khai: assertThrows cho IllegalArgumentException, UserNotFoundException 
     * và AuthenticationException. Kiểm tra lại luồng đặt giá hợp lệ với assertEquals.
     */
    @Test
    void ManagerAuthentication() throws Exception {
        // Khởi tạo AuctionManager
        AuctionManager manager = AuctionManager.getInstance();
        
        // Khởi tạo Seller
        Seller seller = new Seller("s1", "phong", "456", "Lê Hải Phong");
        manager.registerUser(seller);

        // Khởi tạo Bidder
        Bidder bidder = new Bidder("b1", "toan", "123", "Nguyễn Văn Toàn");
        manager.registerUser(bidder);

        // Khởi tạo Item
        Item item = new ItemFactory().createItem(
            "ART",
            "art01",
            "Tác phẩm thứ nhất",
            "Mô tả tác phẩm",
            2_000_000.0
        );

        // Khởi tạo Auction
        Auction auction = new Auction(
        "auction01", 
        item, 
        seller,
        LocalDateTime.now().plusDays(1)
        );
        manager.createAuction(auction);

        // Test Auction với auctionId không tồn tại -> IllegalArgumentException
        assertThrows(IllegalArgumentException.class, () -> manager.placeBid("auction02", "b1", 2_500_000.0));

        // Test Bidder với bidderId/username không tồn tại -> UserNotFoundException
        assertThrows(UserNotFoundException.class, () -> manager.placeBid("auction01", "tu", 2_500_000.0));

        // Test Seller tự đặt giá -> AuthenticationException
        assertThrows(AuthenticationException.class, () -> manager.placeBid("auction01", "phong", 2_500_000.0));

        // Test Bidder đặt giá hợp lệ thành công
        auction.setStatus(AuctionStatus.RUNNING);

        manager.placeBid("auction01", "toan", 2_500_000.0);
        Auction auction_check = manager.getAuction("auction01").orElseThrow(() -> new AssertionError("Không tìm thấy auction"));

        assertEquals(2_500_000, auction_check.getCurrentPrice());
        assertEquals("b1", auction_check.getCurrentWinner().getId());
        assertEquals(1, auction_check.getBidHistory().size());
    }
}