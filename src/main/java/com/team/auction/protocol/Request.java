package com.team.auction.protocol;

import java.util.Map;

/**
 * Mục tiêu: Đóng gói thông điệp yêu cầu từ Client gửi lên Server dạng JSON.
 * Lý do: Thống nhất cấu trúc giao tiếp trên TCP Socket cho mọi action.
 * Triển khai: Lưu action, dữ liệu tham số dạng Map và requestId để đối chiếu phản hồi.
 */
public class Request {

  private String action;
  private Map<String, Object> data;
  private String requestId;

  /**
   * Mục tiêu: Constructor mặc định phục vụ deserialize JSON.
   * Lý do: Gson cần constructor không tham số để khởi tạo đối tượng.
   * Triển khai: Khởi tạo rỗng.
   */
  public Request() {}

  /**
   * Mục tiêu: Tạo Request đầy đủ thông tin action, data và requestId.
   * Lý do: Hỗ trợ Client gửi yêu cầu bất đồng bộ và ghép đúng phản hồi.
   * Triển khai: Gán các trường tương ứng.
   */
  public Request(String action, Map<String, Object> data, String requestId) {
    this.action = action;
    this.data = data;
    this.requestId = requestId;
  }

  public String getAction() {
    return action;
  }

  public void setAction(String action) {
    this.action = action;
  }

  public Map<String, Object> getData() {
    return data;
  }

  public void setData(Map<String, Object> data) {
    this.data = data;
  }

  public String getRequestId() {
    return requestId;
  }

  public void setRequestId(String requestId) {
    this.requestId = requestId;
  }
}
