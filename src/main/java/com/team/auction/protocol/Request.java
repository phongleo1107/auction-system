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

  /** Khởi tạo đối tượng Request rỗng phục vụ deserialize JSON. */
  public Request() {}

  /** Khởi tạo Request với đầy đủ action, dữ liệu tham số và requestId. */
  public Request(String action, Map<String, Object> data, String requestId) {
    this.action = action;
    this.data = data;
    this.requestId = requestId;
  }

  /** Lấy tên hành động của yêu cầu. */
  public String getAction() {
    return action;
  }

  /** Gán tên hành động cho yêu cầu. */
  public void setAction(String action) {
    this.action = action;
  }

  /** Lấy bản đồ dữ liệu tham số của yêu cầu. */
  public Map<String, Object> getData() {
    return data;
  }

  /** Gán bản đồ dữ liệu tham số cho yêu cầu. */
  public void setData(Map<String, Object> data) {
    this.data = data;
  }

  /** Lấy mã định danh requestId để đối chiếu phản hồi. */
  public String getRequestId() {
    return requestId;
  }

  /** Gán mã định danh requestId cho yêu cầu. */
  public void setRequestId(String requestId) {
    this.requestId = requestId;
  }
}
