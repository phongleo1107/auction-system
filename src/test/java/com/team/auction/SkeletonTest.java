package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.dao.FileDAO;
import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.AuthenticationException;
import com.team.auction.exception.InvalidBidException;
import com.team.auction.factory.ItemFactory;
import com.team.auction.model.Admin;
import com.team.auction.model.Art;
import com.team.auction.model.Auction;
import com.team.auction.model.AuctionStatus;
import com.team.auction.model.Bidder;
import com.team.auction.model.Electronics;
import com.team.auction.model.Item;
import com.team.auction.model.Seller;
import com.team.auction.model.User;
import com.team.auction.model.Vehicle;
import com.team.auction.network.protocol.Request;
import com.team.auction.network.protocol.Response;
import com.team.auction.service.AuctionManager;
import java.io.File;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Bộ kiểm thử tự động (Unit Tests) theo chuẩn TDD dành cho các thành viên nhóm.
 * <p>
 * Hướng dẫn sử dụng:
 * 1. Khi chưa code, các test sẽ ném UnsupportedOperationException("TODO").
 * 2. Khi mỗi thành viên hoàn thiện phần việc của mình, chạy test tương ứng để kiểm tra tính đúng đắn.
 * 3. Chạy toàn bộ test: mvn test
 * 4. Chạy từng test đơn lẻ: mvn test -Dtest=SkeletonTest#testUserInheritanceAndPolymorphism
 */
class SkeletonTest {

  @BeforeEach
  void setUp() {
    try {
      AuctionManager.getInstance().reset();
    } catch (UnsupportedOperationException ignored) {
      // Bỏ qua khi AuctionManager chưa được cài đặt xong
    }
  }

  /**
   * [Thành viên: Nguyễn Văn Toàn - Phần 1, Bài 1]
   * Kiểm tra tính kế thừa và đa hình của cây phân cấp User (Bidder, Seller, Admin).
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
   * [Thành viên: Nguyễn Văn Toàn - Phần 1, Bài 2 & Bài 3]
   * Kiểm tra tạo đối tượng bằng ItemFactory và tính đa hình của Item (Electronics, Art, Vehicle).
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
   * [Thành viên: Nguyễn Văn Toàn & Lê Hải Phong - Phần 1, Bài 4 & 5 / Phần 2, Bài 1]
   * Kiểm tra vòng đời đặt giá trong Auction, ném AuctionClosedException và InvalidBidException.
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
   * [Thành viên: Lê Hải Phong - Phần 2, Bài 2, 3 & 4]
   * Kiểm tra AuctionManager Singleton, in-memory Map, placeBid service và AuthenticationException.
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

    Auction loaded = manager.getAuction("auc-10");
    assertNotNull(loaded);
    assertEquals(1500000.0, loaded.getCurrentPrice());
    assertEquals("Người Mua", loaded.getCurrentWinner().getFullName());

    // Seller không được phép đặt giá -> AuthenticationException
    assertThrows(AuthenticationException.class, () -> manager.placeBid("auc-10", "seller1", 2000000.0));
  }

  /**
   * [Thành viên: Lê Hải Phong - Phần 2, Bài 5]
   * Kiểm tra khả năng lưu và đọc đối tượng qua Java Serialization của FileDAO.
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
   * [Thành viên: Vũ Hoàng Anh - Phần 3, Bài 1]
   * Kiểm tra đóng gói gói tin giao thức Request và Response.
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
}
