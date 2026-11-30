package com.team.auction.protocol;

/**
 * Mục tiêu: Định nghĩa trạng thái phản hồi từ Server gửi về Client.
 * Lý do: Phân biệt phản hồi thành công, lỗi nghiệp vụ và sự kiện đẩy realtime.
 * Triển khai: Khai báo 3 giá trị SUCCESS, ERROR và PUSH.
 */
public enum ResponseStatus {
  SUCCESS,
  ERROR,
  PUSH
}
