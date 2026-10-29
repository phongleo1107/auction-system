package com.team.auction.factory;

import com.team.auction.model.Item;

/**
 * Mục đích: Khởi tạo các đối tượng Item cụ thể (Electronics, Art, Vehicle).
 * Lý do: Áp dụng Factory Pattern để đóng gói logic khởi tạo sản phẩm, tách biệt với Client code.
 * Triển khai: Dùng switch-case dựa vào type để tạo và trả về đối tượng con tương ứng của Item.
 */
public class ItemFactory {

  /**
   * Mục đích: Tạo nhanh một đối tượng Item rỗng theo loại.
   * Lý do: Cho phép khởi tạo nhanh khi chỉ mới biết danh mục sản phẩm.
   * Triển khai: Kiểm tra chuỗi type (không phân biệt hoa thường) và new đối tượng tương ứng.
   */
  public Item createItem(String type) {
    // TODO: Sinh viên kiểm tra tính hợp lệ của type:
    // 1. Nếu type == null -> ném IllegalArgumentException
    // 2. Dùng switch-case (không phân biệt hoa/thường) để tạo Electronics, Art hoặc Vehicle
    // 3. Nếu không thuộc 3 loại trên -> ném IllegalArgumentException
    throw new UnsupportedOperationException("TODO: Cài đặt createItem(type)");
  }

  /**
   * Mục đích: Khởi tạo sản phẩm với đầy đủ thông số cơ bản.
   * Lý do: Tiện lợi khi đăng ký sản phẩm mới từ giao diện người dùng hoặc file dữ liệu.
   * Triển khai: Dựa vào type để khởi tạo lớp con và gán thông số id, name, description, startingPrice.
   */
  public Item createItem(String type, String id, String name, String description, double startingPrice) {
    // TODO: Sinh viên gọi createItem(type) rồi gán id, name, description, startingPrice
    throw new UnsupportedOperationException("TODO: Cài đặt createItem(type, id, name, desc, price)");
  }
}
