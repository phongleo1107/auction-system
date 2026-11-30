package com.team.auction.client.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import javafx.scene.control.TextField;

/**
 * Mục tiêu: Hỗ trợ định dạng số tiền nhập vào có dấu phẩy phân cách hàng nghìn và chuyển đổi sang BigDecimal.
 * Lý do: Giúp người dùng nhập giá đấu và số dư dễ đọc, hạn chế nhầm số 0 theo đúng chuẩn giao diện.
 * Triển khai: Gắn listener chống đệ quy trên TextField và cung cấp hàm thuần formatDigits/parseAmount.
 */
public final class MoneyInputFormatter {

  private static final DecimalFormatSymbols US_SYMBOLS = DecimalFormatSymbols.getInstance(Locale.US);

  /** Ngăn khởi tạo lớp tiện ích MoneyInputFormatter. */
  private MoneyInputFormatter() {}

  /**
   * Mục tiêu: Gắn bộ định dạng số tiền tự động phân cách hàng nghìn bằng dấu phẩy cho TextField.
   * Lý do: Người dùng gõ số liên tục sẽ thấy ngay định dạng dễ đọc (VD: 1,000,000).
   * Triển khai: Lắng nghe textProperty với cờ trạng thái để tránh gọi đệ quy khi cập nhật lại chuỗi.
   */
  public static void attach(TextField field) {
    if (field == null) {
      return;
    }
    final boolean[] updating = {false};
    field.textProperty().addListener((obs, oldVal, newVal) -> {
      if (updating[0]) {
        return;
      }
      String formatted = formatDigits(newVal);
      if (!formatted.equals(newVal)) {
        updating[0] = true;
        try {
          field.setText(formatted);
          field.positionCaret(formatted.length());
        } finally {
          updating[0] = false;
        }
      }
    });
  }

  /**
   * Mục tiêu: Lọc chữ số từ chuỗi nhập và chèn dấu phẩy phân cách hàng nghìn.
   * Lý do: Tách logic định dạng thuần khỏi JavaFX control để tái sử dụng và dễ viết unit test.
   * Triển khai: Loại ký tự không phải số, bỏ số 0 thừa đầu chuỗi rồi format bằng DecimalFormat Locale.US.
   */
  public static String formatDigits(String raw) {
    if (raw == null || raw.isBlank()) {
      return "";
    }
    String digits = raw.replaceAll("[^0-9]", "");
    if (digits.isEmpty()) {
      return "";
    }
    digits = digits.replaceFirst("^0+(?!$)", "");
    BigDecimal value = new BigDecimal(digits);
    DecimalFormat formatter = new DecimalFormat("#,###", US_SYMBOLS);
    return formatter.format(value);
  }

  /**
   * Mục tiêu: Chuyển chuỗi tiền đã định dạng dấu phẩy về kiểu BigDecimal.
   * Lý do: Phục vụ kiểm tra hợp lệ (> 0) và gửi payload số tiền chính xác lên Server.
   * Triển khai: Xóa dấu phẩy và khoảng trắng, trả về null nếu chuỗi rỗng hoặc không phải số nguyên dương/0.
   */
  public static BigDecimal parseAmount(String formattedText) {
    if (formattedText == null || formattedText.isBlank()) {
      return null;
    }
    String cleaned = formattedText.replace(",", "").trim();
    if (!cleaned.matches("\\d+")) {
      return null;
    }
    return new BigDecimal(cleaned);
  }

  /**
   * Mục tiêu: Định dạng giá trị BigDecimal thành chuỗi hiển thị kèm đơn vị VNĐ phân cách dấu phẩy.
   * Lý do: Đồng nhất cách hiển thị số dư, doanh thu và giá đấu giá trên toàn bộ màn hình Client.
   * Triển khai: Dùng DecimalFormat với Locale.US và nối hậu tố " VNĐ".
   */
  public static String formatCommaVnd(BigDecimal amount) {
    if (amount == null) {
      return "0 VNĐ";
    }
    DecimalFormat formatter = new DecimalFormat("#,###", US_SYMBOLS);
    return formatter.format(amount) + " VNĐ";
  }
}
