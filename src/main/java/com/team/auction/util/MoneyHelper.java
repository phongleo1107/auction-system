package com.team.auction.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Mục tiêu: Cung cấp các hàm tiện ích định dạng và kiểm tra tiền tệ.
 * Lý do: Thống nhất hiển thị số tiền VNĐ và thao tác BigDecimal trên Client và Server.
 * Triển khai: Dùng BigDecimal và NumberFormat với Locale Việt Nam.
 */
public final class MoneyHelper {

  /** Ngăn khởi tạo trực tiếp lớp tiện ích định dạng tiền tệ. */
  private MoneyHelper() {}

  /** Định dạng số tiền BigDecimal thành chuỗi hiển thị kèm đơn vị VNĐ. */
  public static String formatVnd(BigDecimal amount) {
    if (amount == null) {
      return "0 VNĐ";
    }
    NumberFormat nf = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
    nf.setMaximumFractionDigits(0);
    return nf.format(amount) + " VNĐ";
  }
}
