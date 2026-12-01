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

  /** Ngăn khởi tạo trực tiếp lớp tiện ích chuyển đổi JSON. */
  private JsonHelper() {}

  /**
   * Mục tiêu: Lấy instance Gson dùng chung toàn hệ thống.
   * Lý do: Tái sử dụng cấu hình JSON thread-safe mà không khởi tạo lại nhiều lần.
   * Triển khai: Trả về hằng số GSON đã cấu hình.
   */
  public static Gson gson() {
    return GSON;
  }

  /** Chuyển đối tượng Java thành chuỗi JSON. */
  public static String toJson(Object obj) {
    return GSON.toJson(obj);
  }

  /** Chuyển chuỗi JSON thành đối tượng Java theo kiểu chỉ định. */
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