package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.Vehicle;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.security.PasswordEncoder;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
import com.team.auction.service.ItemManager;
import com.team.auction.service.UserManager;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Theo dõi các hàm skeleton còn TODO trong khung xương mới.
 * Lý do: Xác nhận các điểm TODO ném UnsupportedOperationException trước khi thành viên triển khai.
 * Triển khai: Gọi các phương thức TODO chính và thay bằng assertion nghiệp vụ khi hoàn thiện.
 */
class BacklogTodoTest {

  /** Kiểm tra các phương thức TODO ném UnsupportedOperationException trước khi hoàn thiện. */
  @Test
  void todoMethodsThrowUnsupportedUntilImplemented() {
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
    DataSeeder.run();
    assertEquals(3, UserManager.getInstance().count());
    assertEquals(3, ItemManager.getInstance().count());
    assertEquals(3, AuctionManager.getInstance().count());
    Item art = ItemFactory.createItem(ItemCategory.ART, "Tranh", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.NEW, Map.of());
    assertInstanceOf(Art.class, art);
    Item vehicle = ItemFactory.createItem(ItemCategory.VEHICLE, "Xe", "Mô tả", "s1",
        BigDecimal.TEN, ItemCondition.NEW, Map.of());
    assertInstanceOf(Vehicle.class, vehicle);
    assertThrows(UnsupportedOperationException.class, () ->
        UserManager.getInstance().register("u1", "123456", "u1@gmail.com", "U1", Role.NORMAL));
    assertThrows(UnsupportedOperationException.class, () ->
        BidManager.getInstance().getBidHistory("a1"));
  }
}
