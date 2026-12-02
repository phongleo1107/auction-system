package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

import com.team.auction.model.entity.Art;
import com.team.auction.model.entity.Electronics;
import com.team.auction.model.entity.Item;
import com.team.auction.model.entity.OtherItem;
import com.team.auction.model.enums.ItemCategory;
import com.team.auction.model.enums.ItemCondition;
import com.team.auction.model.exception.AuctionException;
import com.team.auction.model.factory.ItemFactory;
import com.team.auction.service.ItemManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * Mục tiêu: Kiểm thử đơn vị cho ItemManager với JUnit 5 và Mockito.
 * Lý do: Xác nhận validate đầu vào, chuẩn hóa tham số, gọi ItemFactory và lọc sản phẩm theo Seller.
 * Triển khai: Mock static ItemFactory để tách biệt phụ thuộc khỏi phần việc của thành viên khác.
 */
class ItemManagerTest {

  private ItemManager itemManager;
  private MockedStatic<ItemFactory> factoryMock;

  /** Thiết lập ItemManager sạch và mock ItemFactory trước mỗi bài test. */
  @BeforeEach
  void setUp() {
    itemManager = ItemManager.getInstance();
    itemManager.reset();
    factoryMock = Mockito.mockStatic(ItemFactory.class);
    factoryMock.when(() -> ItemFactory.createItem(
        any(ItemCategory.class),
        anyString(),
        anyString(),
        anyString(),
        any(BigDecimal.class),
        any(ItemCondition.class),
        anyMap()
    )).thenAnswer(inv -> {
      ItemCategory category = inv.getArgument(0);
      String name = inv.getArgument(1);
      String description = inv.getArgument(2);
      String sellerId = inv.getArgument(3);
      BigDecimal startingPrice = inv.getArgument(4);
      ItemCondition condition = inv.getArgument(5);
      if (category == ItemCategory.ART) {
        return new Art(name, description, sellerId, startingPrice, condition, "Artist", 2024, "Oil");
      }
      if (category == ItemCategory.ELECTRONICS) {
        return new Electronics(
            name, description, sellerId, startingPrice, condition, "Brand", "Model", 12);
      }
      return new OtherItem(name, description, sellerId, startingPrice, condition);
    });
  }

  /** Đóng mock ItemFactory và đặt lại ItemManager sau mỗi bài test. */
  @AfterEach
  void tearDown() {
    factoryMock.close();
    itemManager.reset();
  }

  /** Kiểm tra tạo sản phẩm hợp lệ qua ItemFactory, chuẩn hóa giá trị mặc định và lưu vào DAO. */
  @Test
  @DisplayName("createItem: gọi ItemFactory, áp dụng giá trị mặc định và lưu vào ItemDao")
  void testCreateItemAndDefaults() {
    Item art = itemManager.createItem(
        ItemCategory.ART, " Tranh sơn dầu ", " Bản gốc ", " seller-1 ",
        new BigDecimal("500000"), ItemCondition.NEW, Map.of("artist", "A"));
    assertEquals("Tranh sơn dầu", art.getName());
    assertEquals("Bản gốc", art.getDescription());
    assertEquals("seller-1", art.getSellerId());
    assertEquals(ItemCategory.ART, art.getCategory());
    assertEquals(ItemCondition.NEW, art.getCondition());

    Item fallback = itemManager.createItem(
        null, "Đồ sưu tầm", null, "seller-2", new BigDecimal("100000"), null, null);
    assertEquals(ItemCategory.OTHER, fallback.getCategory());
    assertEquals(ItemCondition.USED, fallback.getCondition());
    assertEquals("", fallback.getDescription());

    factoryMock.verify(() -> ItemFactory.createItem(
        eq(ItemCategory.OTHER),
        eq("Đồ sưu tầm"),
        eq(""),
        eq("seller-2"),
        eq(new BigDecimal("100000")),
        eq(ItemCondition.USED),
        eq(Map.of())
    ));
    assertEquals(2, itemManager.count());
    assertTrue(itemManager.findById(art.getId()).isPresent());
  }

  /** Kiểm tra chặn đầu vào không hợp lệ khi tạo sản phẩm. */
  @Test
  @DisplayName("createItem: ném AuctionException khi tên, sellerId rỗng hoặc giá khởi điểm <= 0")
  void testCreateItemValidation() {
    assertThrows(AuctionException.class, () -> itemManager.createItem(
        ItemCategory.ART, " ", "Desc", "seller-1", BigDecimal.TEN, ItemCondition.NEW, Map.of()));
    assertThrows(AuctionException.class, () -> itemManager.createItem(
        ItemCategory.ART, "Tranh", "Desc", " ", BigDecimal.TEN, ItemCondition.NEW, Map.of()));
    assertThrows(AuctionException.class, () -> itemManager.createItem(
        ItemCategory.ART, "Tranh", "Desc", "seller-1", null, ItemCondition.NEW, Map.of()));
    assertThrows(AuctionException.class, () -> itemManager.createItem(
        ItemCategory.ART, "Tranh", "Desc", "seller-1", BigDecimal.ZERO, ItemCondition.NEW, Map.of()));
    assertThrows(AuctionException.class, () -> itemManager.createItem(
        ItemCategory.ART, "Tranh", "Desc", "seller-1", new BigDecimal("-5"), ItemCondition.NEW, Map.of()));
    assertEquals(0, itemManager.count());
  }

  /** Kiểm tra lọc danh sách sản phẩm theo sellerId và xử lý guard đầu vào rỗng. */
  @Test
  @DisplayName("findBySellerId / findById / findAll: lọc đúng theo Seller và trả danh sách bất biến")
  void testFindBySellerAndGuards() {
    Item laptop = itemManager.createItem(
        ItemCategory.ELECTRONICS, "Laptop", "Desc", "seller-1",
        new BigDecimal("15000000"), ItemCondition.LIKE_NEW, Map.of());
    itemManager.createItem(
        ItemCategory.ART, "Tranh", "Desc", "seller-2",
        new BigDecimal("2000000"), ItemCondition.NEW, Map.of());

    List<Item> seller1Items = itemManager.findBySellerId(" seller-1 ");
    assertEquals(1, seller1Items.size());
    assertEquals(laptop.getId(), seller1Items.get(0).getId());
    assertEquals(2, itemManager.findAll().size());
    assertTrue(itemManager.findBySellerId(" ").isEmpty());
    assertTrue(itemManager.findBySellerId(null).isEmpty());
    assertTrue(itemManager.findById(" ").isEmpty());
    assertThrows(UnsupportedOperationException.class, () -> seller1Items.clear());
  }
}
