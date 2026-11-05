package com.team.auction.network.protocol;

import java.io.Serializable;

/**
 * Mục đích: Gói tin phản hồi từ Server gửi về cho Client qua Socket.
 * Lý do: Chuẩn hóa kết quả xử lý gồm trạng thái (success), lời nhắn (message) và dữ liệu trả về (data).
 * Triển khai: Implements Serializable, cung cấp constructor và getter/setter.
 */
public class Response implements Serializable {
  private static final long serialVersionUID = 1L;
  private boolean success;
  private String message;
  private Object data;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính của gói tin Response:
  // - success: boolean (Trạng thái thành công hay thất bại của yêu cầu)
  // - message: String (Thông báo kết quả hoặc mô tả lỗi)
  // - data: Object (Dữ liệu trả về nếu có)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo gói tin phản hồi rỗng.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Constructor mặc định.
   */
  public Response() {}

  /**
   * Mục đích: Khởi tạo phản hồi với trạng thái và thông báo.
   * Lý do: Dùng khi chỉ cần báo thành công hoặc thông báo lỗi đơn giản.
   * Triển khai: Gán success và message, data để null.
   */
  public Response(boolean success, String message) {
    // TODO: Sinh viên tự gán success, message (data = null)
  }

  /**
   * Mục đích: Khởi tạo phản hồi với đầy đủ trạng thái, thông báo và dữ liệu.
   * Lý do: Dùng khi cần trả về danh sách phiên hoặc dữ liệu sau khi xử lý thành công.
   * Triển khai: Gán các trường success, message và data.
   */
  public Response(boolean success, String message, Object data) {
    // TODO: Sinh viên tự gán success, message, data
  }

  /**
   * Mục đích: Lấy trạng thái thành công hay thất bại của phản hồi.
   * Lý do: Cho phép Client kiểm tra nhanh kết quả thực thi yêu cầu.
   * Triển khai: Trả về trường success.
   */
  public boolean isSuccess() {
    // TODO: Sinh viên trả về trường success sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt isSuccess()");
  }

  /**
   * Mục đích: Cập nhật trạng thái thành công.
   * Lý do: Cho phép thay đổi cờ thành công của gói tin.
   * Triển khai: Gán giá trị vào trường success.
   */
  public void setSuccess(boolean success) {
    // TODO: Sinh viên gán giá trị cho trường success sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setSuccess()");
  }

  /**
   * Mục đích: Lấy thông điệp mô tả kết quả xử lý.
   * Lý do: Hiển thị thông báo hoặc chi tiết lỗi lên giao diện người dùng.
   * Triển khai: Trả về trường message.
   */
  public String getMessage() {
    // TODO: Sinh viên trả về trường message sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getMessage()");
  }

  /**
   * Mục đích: Cập nhật thông điệp phản hồi.
   * Lý do: Cho phép gán nội dung thông báo.
   * Triển khai: Gán giá trị vào trường message.
   */
  public void setMessage(String message) {
    // TODO: Sinh viên gán giá trị cho trường message sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setMessage()");
  }

  /**
   * Mục đích: Lấy đối tượng dữ liệu trả về từ Server.
   * Lý do: Client trích xuất dữ liệu (danh sách phiên, thông tin phiên mới...).
   * Triển khai: Trả về trường data.
   */
  public Object getData() {
    // TODO: Sinh viên trả về trường data sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getData()");
  }

  /**
   * Mục đích: Cập nhật đối tượng dữ liệu trả về.
   * Lý do: Cho phép Server đính kèm dữ liệu vào phản hồi.
   * Triển khai: Gán giá trị vào trường data.
   */
  public void setData(Object data) {
    // TODO: Sinh viên gán giá trị cho trường data sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setData()");
  }

  @Override 
  public String toString() {
    return "Response{" +
            "success=" + success +
            ", message='" + message + '\'' +
            ", data=" + data +
            '}';
  }
}
