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

  /** Khởi tạo đối tượng Response rỗng phục vụ deserialize JSON. */
  public Response() {}

  /** Khởi tạo Response với đầy đủ thông tin phản hồi. */
  public Response(String action, ResponseStatus status, String message, Object data, String requestId) {
    this.action = action;
    this.status = status;
    this.message = message;
    this.data = data;
    this.requestId = requestId;
  }

  /** Tạo Response thành công kèm dữ liệu và requestId. */
  public static Response success(String action, String message, Object data, String requestId) {
    return new Response(action, ResponseStatus.SUCCESS, message, data, requestId);
  }

  /** Tạo Response lỗi kèm thông báo và requestId. */
  public static Response error(String action, String message, String requestId) {
    return new Response(action, ResponseStatus.ERROR, message, null, requestId);
  }

  /** Tạo Response sự kiện đẩy realtime từ Server tới Client. */
  public static Response push(String action, String message, Object data) {
    return new Response(action, ResponseStatus.PUSH, message, data, null);
  }

  /** Kiểm tra phản hồi có trạng thái SUCCESS hay không. */
  public boolean isSuccess() {
    return status == ResponseStatus.SUCCESS;
  }

  /** Lấy tên hành động gắn với phản hồi. */
  public String getAction() {
    return action;
  }

  /** Lấy trạng thái phản hồi. */
  public ResponseStatus getStatus() {
    return status;
  }

  /** Lấy thông điệp mô tả kết quả phản hồi. */
  public String getMessage() {
    return message;
  }

  /** Lấy dữ liệu đính kèm của phản hồi. */
  public Object getData() {
    return data;
  }

  /** Lấy mã định danh requestId tương ứng của phản hồi. */
  public String getRequestId() {
    return requestId;
  }
}
