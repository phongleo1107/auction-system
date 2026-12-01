package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.team.auction.bootstrap.DataSeeder;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.security.PasswordEncoder;
import com.team.auction.service.AuctionManager;
import com.team.auction.service.BidManager;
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
    assertThrows(UnsupportedOperationException.class, PasswordEncoder::generateSalt);
    assertThrows(UnsupportedOperationException.class, DataSeeder::run);
    assertThrows(UnsupportedOperationException.class, () ->
        ItemFactory.createItem(ItemCategory.ART, "Tranh", "Mô tả", "s1",
            BigDecimal.TEN, ItemCondition.NEW, Map.of()));
    assertThrows(UnsupportedOperationException.class, () ->
        UserManager.getInstance().register("u1", "123456", "u1@gmail.com", "U1", Role.NORMAL));
    assertThrows(UnsupportedOperationException.class, () ->
        AuctionManager.getInstance().listAuctions(null, null, null));
    assertThrows(UnsupportedOperationException.class, () ->
        BidManager.getInstance().getBidHistory("a1"));
  }
}
