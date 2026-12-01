package com.team.auction.client.util;

import javafx.scene.control.TextField;

/**
 * Mục tiêu: Hỗ trợ định dạng số tiền nhập vào có dấu phẩy phân cách hàng nghìn.
 * Lý do: Giúp người dùng nhập giá đấu và số dư dễ đọc, hạn chế nhầm số 0.
 * Triển khai: TODO gắn listener cho TextField để format tự động.
 */
public final class MoneyInputFormatter {

  /** Ngăn khởi tạo lớp tiện ích MoneyInputFormatter. */
  private MoneyInputFormatter() {}

  /** Gắn bộ định dạng số tiền phân cách hàng nghìn cho TextField. */
  public static void attach(TextField field) {
    // TODO: Gắn formatter phân cách hàng nghìn theo dấu phẩy cho TextField.
  }
}
