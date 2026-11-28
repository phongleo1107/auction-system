package com.team.auction.protocol;

/**
 * Mục tiêu: Đóng gói thông điệp phản hồi hoặc push event từ Server gửi về Client.
 * Lý do: Chuẩn hóa dữ liệu trả về qua JSON cho cả request-response và broadcast realtime.
 * Triển khai: Lưu action, status, message, payload data và requestId.
 */
public class Response {

  private String action;
  private ResponseStatus status;
  private String message;
  private Object data;
  private String requestId;

  /**
   * Mục tiêu: Constructor mặc định phục vụ deserialize JSON.
   * Lý do: Gson cần constructor không tham số để khởi tạo đối tượng.
   * Triển khai: Khởi tạo rỗng.
   */
  public Response() {}

  /**
   * Mục tiêu: Tạo Response đầy đủ thông tin.
   * Lý do: Dùng chung cho các factory method success, error và push.
   * Triển khai: Gán các trường tương ứng.
   */
  public Response(String action, ResponseStatus status, String message, Object data, String requestId) {
    this.action = action;
    this.status = status;
    this.message = message;
    this.data = data;
    this.requestId = requestId;
  }

  public static Response success(String action, String message, Object data, String requestId) {
    return new Response(action, ResponseStatus.SUCCESS, message, data, requestId);
  }

  public static Response error(String action, String message, String requestId) {
    return new Response(action, ResponseStatus.ERROR, message, null, requestId);
  }

  public static Response push(String action, String message, Object data) {
    return new Response(action, ResponseStatus.PUSH, message, data, null);
  }

  public boolean isSuccess() {
    return status == ResponseStatus.SUCCESS;
  }

  public String getAction() {
    return action;
  }

  public ResponseStatus getStatus() {
    return status;
  }

  public String getMessage() {
    return message;
  }

  public Object getData() {
    return data;
  }

  public String getRequestId() {
    return requestId;
  }
}
