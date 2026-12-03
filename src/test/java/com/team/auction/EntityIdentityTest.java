package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.team.auction.model.entity.OtherItem;
import com.team.auction.model.entity.User;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.enums.Role;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử định danh tự sinh và hợp đồng equals/hashCode trên lớp cơ sở Entity.
 * Lý do: Đảm bảo các thực thể cùng lớp, cùng id được coi là bằng nhau khi dùng trong Set/Map.
 * Triển khai: Kiểm tra phản xạ, đối xứng, khác lớp và trường hợp id bị đặt về null.
 */
class EntityIdentityTest {

  /** Kiểm tra hai User cùng id bằng nhau và có cùng hashCode, khác id thì khác nhau. */
  @Test
  @DisplayName("Hai thực thể cùng lớp và cùng id có equals true và hashCode bằng nhau")
  void testSameClassAndIdAreEqual() {
    User u1 = new User("alice", "h1", "s1", "a@gmail.com", "Alice", Role.NORMAL);
    User u2 = new User("alice2", "h2", "s2", "a2@gmail.com", "Alice 2", Role.NORMAL);

    assertNotNull(u1.getId());
    assertNotNull(u1.getCreatedAt());
    assertNotEquals(u1, u2);

    u2.setId(u1.getId());
    assertEquals(u1, u2);
    assertEquals(u1.hashCode(), u2.hashCode());
    assertEquals(u1, u1);
  }

  /** Kiểm tra thực thể khác lớp hoặc id null không được xem là bằng nhau. */
  @Test
  @DisplayName("Thực thể khác lớp hoặc có id null trả về equals false")
  void testDifferentClassOrNullIdNotEqual() {
    User user = new User("bob", "h", "s", "b@gmail.com", "Bob", Role.NORMAL);
    OtherItem item = new OtherItem("Item", "Desc", user.getId(), BigDecimal.TEN, ItemCondition.NEW);
    item.setId(user.getId());

    assertNotEquals(user, item);
    assertNotEquals(user, null);

    User nullId1 = new User();
    User nullId2 = new User();
    nullId1.setId(null);
    nullId2.setId(null);
    assertNotEquals(nullId1, nullId2);
  }
}
