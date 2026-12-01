package com.team.auction.util;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.ToNumberPolicy;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

/**
 * Mục tiêu: Cung cấp bộ chuyển đổi JSON thống nhất giữa Client và Server.
 * Lý do: Đảm bảo Request và Response giữ nguyên độ chính xác của BigDecimal và định dạng LocalDateTime.
 * Triển khai: Cấu hình Gson dùng chung với ToNumberPolicy.BIG_DECIMAL cùng TypeAdapter cho BigDecimal và LocalDateTime.
 */
public final class JsonHelper {

  private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  private static final Gson GSON = new GsonBuilder()
      .setObjectToNumberStrategy(ToNumberPolicy.BIG_DECIMAL)
      .registerTypeAdapter(BigDecimal.class, new BigDecimalAdapter())
      .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
      .create();

  private JsonHelper() {}

  /**
   * Mục tiêu: Lấy instance Gson dùng chung toàn hệ thống.
   * Lý do: Tái sử dụng cấu hình JSON thread-safe mà không khởi tạo lại nhiều lần.
   * Triển khai: Trả về hằng số GSON đã cấu hình.
   */
  public static Gson gson() {
    return GSON;
  }

  /**
   * Mục tiêu: Chuyển một đối tượng Java thành chuỗi JSON.
   * Lý do: Chuẩn bị dữ liệu gửi qua TCP Socket dạng NDJSON.
   * Triển khai: Gọi GSON.toJson(obj).
   */
  public static String toJson(Object obj) {
    return GSON.toJson(obj);
  }

  /**
   * Mục tiêu: Chuyển chuỗi JSON thành đối tượng Java theo kiểu chỉ định.
   * Lý do: Đọc dữ liệu Request/Response nhận được từ Socket.
   * Triển khai: Gọi GSON.fromJson(json, clazz).
   */
  public static <T> T fromJson(String json, Class<T> clazz) {
    return GSON.fromJson(json, clazz);
  }

  // Tạo class BigDecimalAdapter để xử lý BigDecimal
  private static final class BigDecimalAdapter extends TypeAdapter<BigDecimal> {

    @Override 
    public void write(JsonWriter out, BigDecimal value) throws IOException {
      if (value == null) { // Nếu giá trị là null, ghi null vào JSON
        out.nullValue();
        return;
      }
      out.value(value);
    }

    @Override 
    public BigDecimal read(JsonReader in) throws IOException {
      if (in.peek() == JsonToken.NULL) { // Nếu giá trị là null trong JSON, đọc null và trả về null
        in.nextNull();
        return null;
      }
      return new BigDecimal(in.nextString()); // Đọc giá trị BigDecimal từ JSON
    }
  }

  // Tạo class LocalDateTimeAdapter để xử lý LocalDateTime
  private static final class LocalDateTimeAdapter extends TypeAdapter<LocalDateTime> {
    
    @Override
    public void write(JsonWriter out, LocalDateTime value) throws IOException {
      if (value == null) { // Nếu giá trị là null, ghi null vào JSON
        out.nullValue();
        return;
      }
      out.value(value.format(ISO_FORMATTER)); // Ghi LocalDateTime theo định dạng ISO
    }

    @Override 
    public LocalDateTime read(JsonReader in) throws IOException {
      if (in.peek() == JsonToken.NULL) { // Nếu giá trị là null trong JSON, đọc null và trả về null
        in.nextNull();
        return null;
      }
      return LocalDateTime.parse(in.nextString(), ISO_FORMATTER);
    }
  }
}