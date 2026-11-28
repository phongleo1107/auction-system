package com.team.auction.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Mục tiêu: Cung cấp bộ chuyển đổi JSON thống nhất giữa Client và Server.
 * Lý do: Đảm bảo Request và Response được serialize/deserialize đúng định dạng.
 * Triển khai: Cấu hình Gson với adapter cho LocalDateTime.
 */
public final class JsonHelper {

  private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

  private static final Gson GSON = new GsonBuilder()
      .registerTypeAdapter(LocalDateTime.class,
          (JsonSerializer<LocalDateTime>) (src, typeOfSrc, ctx) ->
              new JsonPrimitive(src.format(ISO_FORMATTER)))
      .registerTypeAdapter(LocalDateTime.class,
          (JsonDeserializer<LocalDateTime>) (json, typeOfT, ctx) ->
              LocalDateTime.parse(json.getAsString(), ISO_FORMATTER))
      .create();

  private JsonHelper() {}

  /**
   * Mục tiêu: Lấy instance Gson dùng chung toàn hệ thống.
   * Lý do: Tái sử dụng cấu hình JSON mà không khởi tạo lại nhiều lần.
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
}
