package com.team.auction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mục tiêu: Kiểm thử đơn vị cho ItemFactory trên đầy đủ 4 danh mục và các biên dữ liệu đầu vào.
 * Lý do: Xác nhận Factory Method tạo đúng lớp con, ép kiểu thuộc tính an toàn và chặn dữ liệu sai.
 * Triển khai: Kiểm tra Electronics, Art, Vehicle, OtherItem, giá trị mặc định và các ngoại lệ IllegalArgumentException.
 */
class ItemFactoryTest {

  /** Kiểm tra tạo đúng Electronics, Art, Vehicle với thuộc tính kiểu Number và String từ JSON. */
  @Test
  @DisplayName("ItemFactory tạo đúng Electronics, Art, Vehicle kèm thuộc tính chi tiết")
  void testCreateSpecializedCategories() {
    Item electronics = ItemFactory.createItem(
        ItemCategory.ELECTRONICS,
        "  iPhone 15 Pro  ",
        " Fullbox ",
        "seller-1",
        new BigDecimal("25000000"),
        ItemCondition.NEW,
        Map.of("brand", "Apple", "model", "15 Pro", "warrantyMonths", "12"));
    Electronics eItem = assertInstanceOf(Electronics.class, electronics);
    assertEquals("iPhone 15 Pro", eItem.getName());
    assertEquals("Fullbox", eItem.getDescription());
    assertEquals("Apple", eItem.getBrand());
    assertEquals("15 Pro", eItem.getModel());
    assertEquals(12, eItem.getWarrantyMonths());

    Item art = ItemFactory.createItem(
        ItemCategory.ART,
        "Hà Nội phố",
        "Sơn dầu",
        "seller-1",
        new BigDecimal("3000000"),
        ItemCondition.USED,
        Map.of("artist", "Bùi Xuân Phái", "yearCreated", 1985, "medium", "Canvas"));
    Art aItem = assertInstanceOf(Art.class, art);
    assertEquals("Bùi Xuân Phái", aItem.getArtist());
    assertEquals(1985, aItem.getYearCreated());
    assertEquals("Canvas", aItem.getMedium());

    Item vehicle = ItemFactory.createItem(
        ItemCategory.VEHICLE,
        "Toyota Camry",
        "Một đời chủ",
        "seller-1",
        new BigDecimal("950000000"),
        ItemCondition.LIKE_NEW,
        Map.of("make", "Toyota", "model", "2.5Q", "year", "2022", "mileageKm", 15000));
    Vehicle vItem = assertInstanceOf(Vehicle.class, vehicle);
    assertEquals("Toyota", vItem.getMake());
    assertEquals("2.5Q", vItem.getModel());
    assertEquals(2022, vItem.getYear());
    assertEquals(15000, vItem.getMileageKm());

    Item fashion = ItemFactory.createItem(
        ItemCategory.FASHION,
        "Áo khoác da",
        "Hàng chính hãng",
        "seller-1",
        new BigDecimal("4500000"),
        ItemCondition.NEW,
        Map.of("brand", "Gucci", "size", "L", "material", "Da thật"),
        "images/fashion_jacket.png");
    Fashion fItem = assertInstanceOf(Fashion.class, fashion);
    assertEquals(ItemCategory.FASHION, fItem.getCategory());
    assertEquals("Gucci", fItem.getBrand());
    assertEquals("L", fItem.getSize());
    assertEquals("Da thật", fItem.getMaterial());
    assertEquals("images/fashion_jacket.png", fItem.getImageUrl());

    Item collectible = ItemFactory.createItem(
        ItemCategory.COLLECTIBLE,
        "Đồng xu cổ Đông Dương",
        "Bạc nguyên bản",
        "seller-1",
        new BigDecimal("12000000"),
        ItemCondition.USED,
        Map.of("origin", "Đông Dương", "year", "1905", "rarity", "Giới hạn",
            "imageUrl", "data:image/jpeg;base64,abc123"));
    Collectible cItem = assertInstanceOf(Collectible.class, collectible);
    assertEquals(ItemCategory.COLLECTIBLE, cItem.getCategory());
    assertEquals("Đông Dương", cItem.getOrigin());
    assertEquals(1905, cItem.getYear());
    assertEquals("Giới hạn", cItem.getRarity());
    assertEquals("data:image/jpeg;base64,abc123", cItem.getImageUrl());

    cItem.setImageUrl("   ");
    assertNull(cItem.getImageUrl());
  }

  /** Kiểm tra tạo OtherItem và áp dụng giá trị mặc định khi description, condition hoặc attributes null. */
  @Test
  @DisplayName("ItemFactory tạo OtherItem và gán giá trị mặc định an toàn khi thiếu tham số tùy chọn")
  void testCreateOtherItemAndDefaults() {
    Item other = ItemFactory.createItem(
        ItemCategory.OTHER,
        "Đồng hồ cổ",
        null,
        "seller-2",
        new BigDecimal("500000"),
        null,
        null);
    assertInstanceOf(OtherItem.class, other);
    assertEquals("", other.getDescription());
    assertEquals(ItemCondition.NEW, other.getCondition());

    Electronics fallbackElectronics = assertInstanceOf(Electronics.class,
        ItemFactory.createItem(
            ItemCategory.ELECTRONICS, "Laptop", "Desc", "seller-2",
            new BigDecimal("1000000"), ItemCondition.USED, Map.of()));
    assertEquals("Chưa rõ", fallbackElectronics.getBrand());
    assertEquals(0, fallbackElectronics.getWarrantyMonths());
  }

  /** Kiểm tra các trường hợp đầu vào không hợp lệ đều ném IllegalArgumentException. */
  @Test
  @DisplayName("ItemFactory ném IllegalArgumentException với tham số hoặc thuộc tính số sai")
  void testInvalidInputsThrowIllegalArgumentException() {
    assertThrows(IllegalArgumentException.class, () -> ItemFactory.createItem(
        null, "A", "B", "s1", BigDecimal.TEN, ItemCondition.NEW, Map.of()));
    assertThrows(IllegalArgumentException.class, () -> ItemFactory.createItem(
        ItemCategory.OTHER, "  ", "B", "s1", BigDecimal.TEN, ItemCondition.NEW, Map.of()));
    assertThrows(IllegalArgumentException.class, () -> ItemFactory.createItem(
        ItemCategory.OTHER, "A", "B", "", BigDecimal.TEN, ItemCondition.NEW, Map.of()));
    assertThrows(IllegalArgumentException.class, () -> ItemFactory.createItem(
        ItemCategory.OTHER, "A", "B", "s1", BigDecimal.ZERO, ItemCondition.NEW, Map.of()));
    assertThrows(IllegalArgumentException.class, () -> ItemFactory.createItem(
        ItemCategory.ELECTRONICS, "A", "B", "s1", BigDecimal.TEN, ItemCondition.NEW,
        Map.of("warrantyMonths", -3)));
    assertThrows(IllegalArgumentException.class, () -> ItemFactory.createItem(
        ItemCategory.VEHICLE, "A", "B", "s1", BigDecimal.TEN, ItemCondition.NEW,
        Map.of("mileageKm", "abc")));
  }

  /** Kiểm tra hợp đồng khóa attributes công khai theo từng danh mục và tính bất biến cho Controller/Client. */
  @Test
  @DisplayName("ItemFactory công khai đầy đủ hợp đồng khóa attributes bất biến cho 6 danh mục Controller/Client")
  void testSupportedAttributeKeysContract() {
    Map<ItemCategory, List<String>> contract = ItemFactory.getSupportedAttributeKeys();
    assertEquals(6, contract.size());
    assertEquals(
        List.of(ItemFactory.ATTR_BRAND, ItemFactory.ATTR_MODEL, ItemFactory.ATTR_WARRANTY_MONTHS),
        ItemFactory.getSupportedAttributeKeys(ItemCategory.ELECTRONICS));
    assertEquals(
        List.of(ItemFactory.ATTR_ARTIST, ItemFactory.ATTR_YEAR_CREATED, ItemFactory.ATTR_MEDIUM),
        ItemFactory.getSupportedAttributeKeys(ItemCategory.ART));
    assertEquals(
        List.of(
            ItemFactory.ATTR_MAKE,
            ItemFactory.ATTR_MODEL,
            ItemFactory.ATTR_YEAR,
            ItemFactory.ATTR_MILEAGE_KM),
        ItemFactory.getSupportedAttributeKeys(ItemCategory.VEHICLE));
    assertEquals(
        List.of(ItemFactory.ATTR_BRAND, ItemFactory.ATTR_SIZE, ItemFactory.ATTR_MATERIAL),
        ItemFactory.getSupportedAttributeKeys(ItemCategory.FASHION));
    assertEquals(
        List.of(ItemFactory.ATTR_ORIGIN, ItemFactory.ATTR_YEAR, ItemFactory.ATTR_RARITY),
        ItemFactory.getSupportedAttributeKeys(ItemCategory.COLLECTIBLE));
    assertEquals(List.of(), ItemFactory.getSupportedAttributeKeys(ItemCategory.OTHER));

    assertThrows(IllegalArgumentException.class, () -> ItemFactory.getSupportedAttributeKeys(null));
    assertThrows(UnsupportedOperationException.class,
        () -> contract.put(ItemCategory.OTHER, List.of("x")));
    assertThrows(UnsupportedOperationException.class,
        () -> ItemFactory.getSupportedAttributeKeys(ItemCategory.ELECTRONICS).add("x"));

    Art artWithAlias = assertInstanceOf(Art.class, ItemFactory.createItem(
        ItemCategory.ART, "Tranh sơn mài", "Mô tả", "s1", new BigDecimal("500000"),
        ItemCondition.USED, Map.of(ItemFactory.ATTR_ARTIST, "Nguyễn Gia Trí", ItemFactory.ATTR_YEAR, 1960)));
    assertEquals(1960, artWithAlias.getYearCreated());

    Vehicle vehicleWithAlias = assertInstanceOf(Vehicle.class, ItemFactory.createItem(
        ItemCategory.VEHICLE, "Honda SH", "Mô tả", "s1", new BigDecimal("80000000"),
        ItemCondition.LIKE_NEW, Map.of(ItemFactory.ATTR_BRAND, "Honda", ItemFactory.ATTR_MODEL, "160i")));
    assertEquals("Honda", vehicleWithAlias.getMake());

    Fashion fashionWithAlias = assertInstanceOf(Fashion.class, ItemFactory.createItem(
        ItemCategory.FASHION, "Túi xách", "Mô tả", "s1", new BigDecimal("2000000"),
        ItemCondition.NEW, Map.of(ItemFactory.ATTR_MEDIUM, "Vải bố")));
    assertEquals("Vải bố", fashionWithAlias.getMaterial());
    assertEquals("Chưa rõ", fashionWithAlias.getBrand());

    Collectible collectibleWithAlias = assertInstanceOf(Collectible.class, ItemFactory.createItem(
        ItemCategory.COLLECTIBLE, "Tem cổ", "Mô tả", "s1", new BigDecimal("900000"),
        ItemCondition.USED, Map.of(ItemFactory.ATTR_YEAR_CREATED, 1954)));
    assertEquals(1954, collectibleWithAlias.getYear());
    assertEquals("Chưa rõ", collectibleWithAlias.getOrigin());
  }

  /** Kiểm tra tính đa hình trên Item qua getSpecificAttributes() và getSpecificationSummary() cho cả 6 lớp con. */
  @Test
  @DisplayName("Đa hình Item: gọi getSpecificAttributes và getSpecificationSummary qua tham chiếu Item không cần instanceof")
  void testPolymorphicItemAttributesAndSummary() {
    List<Item> catalog = List.of(
        ItemFactory.createItem(ItemCategory.ELECTRONICS, "iPhone", "Mô tả", "s1",
            new BigDecimal("1000"), ItemCondition.NEW,
            Map.of(ItemFactory.ATTR_BRAND, "Apple", ItemFactory.ATTR_MODEL, "15 Pro",
                ItemFactory.ATTR_WARRANTY_MONTHS, 12)),
        ItemFactory.createItem(ItemCategory.ART, "Hà Nội phố", "Mô tả", "s1",
            new BigDecimal("2000"), ItemCondition.USED,
            Map.of(ItemFactory.ATTR_ARTIST, "Bùi Xuân Phái", ItemFactory.ATTR_YEAR_CREATED, 1985,
                ItemFactory.ATTR_MEDIUM, "Sơn dầu")),
        ItemFactory.createItem(ItemCategory.VEHICLE, "Camry", "Mô tả", "s1",
            new BigDecimal("3000"), ItemCondition.LIKE_NEW,
            Map.of(ItemFactory.ATTR_MAKE, "Toyota", ItemFactory.ATTR_MODEL, "2.5Q",
                ItemFactory.ATTR_YEAR, 2022, ItemFactory.ATTR_MILEAGE_KM, 15000)),
        ItemFactory.createItem(ItemCategory.FASHION, "Áo khoác", "Mô tả", "s1",
            new BigDecimal("4000"), ItemCondition.NEW,
            Map.of(ItemFactory.ATTR_BRAND, "Gucci", ItemFactory.ATTR_SIZE, "L",
                ItemFactory.ATTR_MATERIAL, "Da thật")),
        ItemFactory.createItem(ItemCategory.COLLECTIBLE, "Xu cổ", "Mô tả", "s1",
            new BigDecimal("5000"), ItemCondition.USED,
            Map.of(ItemFactory.ATTR_ORIGIN, "Đông Dương", ItemFactory.ATTR_YEAR, 1905,
                ItemFactory.ATTR_RARITY, "Hiếm")),
        ItemFactory.createItem(ItemCategory.OTHER, "Vật phẩm khác", "Mô tả", "s1",
            new BigDecimal("6000"), ItemCondition.USED, Map.of()));

    for (Item item : catalog) {
      Map<String, Object> attrs = item.getSpecificAttributes();
      List<String> expectedKeys = ItemFactory.getSupportedAttributeKeys(item.getCategory());
      assertEquals(expectedKeys.size(), attrs.size());
      assertTrue(attrs.keySet().containsAll(expectedKeys));
      assertThrows(UnsupportedOperationException.class, () -> attrs.put("k", "v"));

      String summary = item.getSpecificationSummary();
      assertFalse(summary == null || summary.isBlank());
    }

    assertTrue(catalog.get(0).getSpecificationSummary().contains("Apple"));
    assertTrue(catalog.get(1).getSpecificationSummary().contains("Bùi Xuân Phái"));
    assertTrue(catalog.get(2).getSpecificationSummary().contains("Toyota"));
    assertTrue(catalog.get(3).getSpecificationSummary().contains("Gucci"));
    assertTrue(catalog.get(4).getSpecificationSummary().contains("Đông Dương"));
    assertEquals("Danh mục khác", catalog.get(5).getSpecificationSummary());
  }
}
