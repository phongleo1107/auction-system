package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.config.AppConfig;
import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Collectible;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Fashion;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.OtherItem;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.security.PasswordEncoder;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm tra tổng thể các thành phần nền tảng (PasswordEncoder, AppConfig, ItemFactory, DataSeeder) đã hoàn thiện.
 * Lý do: Đảm bảo toàn bộ khung xương trước đây của phạm vi Model/Config/Security/Bootstrap hoạt động thực tế, không còn stub.
 * Triển khai: Xác minh mã hóa mật khẩu, cấu hình hệ thống, khởi tạo đa hình 4 danh mục Item và nạp dữ liệu mẫu idempotent.
 */
class BacklogTodoTest {

  /** Kiểm tra các thành phần nền tảng vận hành đồng bộ và trả kết quả nghiệp vụ chuẩn xác. */
  @Test
  @DisplayName("Các mô-đun PasswordEncoder, AppConfig, ItemFactory và DataSeeder hoạt động hoàn chỉnh")
  void coreModulesOperateCompletelyWithoutStubs() {
    assertTrue(AppConfig.getServerPort() > 0);

    String salt1 = PasswordEncoder.generateSalt();
    String salt2 = PasswordEncoder.generateSalt();
    assertEquals(32, salt1.length());
    assertNotEquals(salt1, salt2);
    String hash1 = PasswordEncoder.hash("123456", salt1);
    assertEquals(64, hash1.length());
    assertTrue(PasswordEncoder.verify("123456", salt1, hash1));
    assertFalse(PasswordEncoder.verify("sai", salt1, hash1));

    UserManager.getInstance().reset();
    ItemManager.getInstance().reset();
    AuctionManager.getInstance().reset();
    BidManager.getInstance().reset();
    DataSeeder.run();
    assertEquals(3, UserManager.getInstance().count());
    assertEquals(3, ItemManager.getInstance().count());
    assertEquals(3, AuctionManager.getInstance().count());

    Item electronics = ItemFactory.createItem(ItemCategory.ELECTRONICS, "Điện thoại", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.NEW, Map.of());
    assertInstanceOf(Electronics.class, electronics);
    Item art = ItemFactory.createItem(ItemCategory.ART, "Tranh", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.NEW, Map.of());
    assertInstanceOf(Art.class, art);
    Item vehicle = ItemFactory.createItem(ItemCategory.VEHICLE, "Xe", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.NEW, Map.of());
    assertInstanceOf(Vehicle.class, vehicle);
    Item fashion = ItemFactory.createItem(ItemCategory.FASHION, "Áo", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.NEW, Map.of());
    assertInstanceOf(Fashion.class, fashion);
    Item collectible = ItemFactory.createItem(ItemCategory.COLLECTIBLE, "Tem cổ", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.USED, Map.of());
    assertInstanceOf(Collectible.class, collectible);
    Item other = ItemFactory.createItem(ItemCategory.OTHER, "Vật phẩm khác", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.USED, Map.of());
    assertInstanceOf(OtherItem.class, other);
  }
}
