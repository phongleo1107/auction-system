package com.team.auction.network.protocol;

import java.io.Serializable;

/**
 * Mục đích: Gói tin yêu cầu gửi từ Client lên Server qua kết nối Socket.
 * Lý do: Chuẩn hóa định dạng giao tiếp mạng giữa Client và Server bằng Java ObjectStream.
 * Triển khai: Implements Serializable, chứa tên hành động (action) và đối tượng dữ liệu (payload).
 */
public class Request implements Serializable {
  private static final long serialVersionUID = 1L;
  private String action;
  private Object payload;

  // =========================================================================
  // TODO: Sinh viên tự khai báo các thuộc tính của gói tin Request:
  // - action: String (Tên lệnh hoặc hành động: LOGIN, GET_AUCTIONS, PLACE_BID...)
  // - payload: Object (Dữ liệu đính kèm yêu cầu)
  // =========================================================================

  /**
   * Mục đích: Khởi tạo gói tin yêu cầu rỗng.
   * Lý do: Hỗ trợ serialization.
   * Triển khai: Gán mặc định các trường null.
   */
  public Request() {}

  /**
   * Mục đích: Khởi tạo gói tin với hành động và dữ liệu kèm theo.
   * Lý do: Thuận tiện khi gửi lệnh (LOGIN, GET_AUCTIONS, PLACE_BID) từ Client.
   * Triển khai: Gán giá trị vào thuộc tính action và payload.
   */
  public Request(String action, Object payload) {
    // TODO: Sinh viên tự gán action và payload
  }

  /**
   * Mục đích: Lấy tên hành động của yêu cầu.
   * Lý do: Giúp Server nhận biết loại yêu cầu cần điều phối xử lý.
   * Triển khai: Trả về trường action.
   */
  public String getAction() {
    // TODO: Sinh viên trả về trường action sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getAction()");
  }

  /**
   * Mục đích: Cập nhật tên hành động.
   * Lý do: Cho phép thiết lập lệnh trước khi gửi.
   * Triển khai: Gán giá trị vào trường action.
   */
  public void setAction(String action) {
    // TODO: Sinh viên gán giá trị cho trường action sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setAction()");
  }

  /**
   * Mục đích: Lấy dữ liệu gửi kèm theo yêu cầu.
   * Lý do: Cung cấp thông tin chi tiết (tài khoản đăng nhập, số tiền đặt giá...).
   * Triển khai: Trả về trường payload.
   */
  public Object getPayload() {
    // TODO: Sinh viên trả về trường payload sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt getPayload()");
  }

  /**
   * Mục đích: Cập nhật dữ liệu gửi kèm yêu cầu.
   * Lý do: Cho phép đính kèm đối tượng dữ liệu vào gói tin.
   * Triển khai: Gán giá trị vào trường payload.
   */
  public void setPayload(Object payload) {
    // TODO: Sinh viên gán giá trị cho trường payload sau khi đã khai báo
    throw new UnsupportedOperationException("TODO: Cài đặt setPayload()");
  }

  @Override 
  public String toString(){
    return "Request{" +
            "action='" + action + '\'' +
            ", payload=" + payload +
            '}';
  }
}
