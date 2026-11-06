package com.team.auction.exception;

/**
 * Mục đích: Ngoại lệ báo hiệu ID phiên đấu giá đã tồn tại khi tạo phiên mới.
 * Lý do: Cho phép tầng service từ chối tạo phiên trùng ID và tầng network gửi thông báo về Client.
 * Triển khai: Kế thừa RuntimeException (unchecked exception), nên không bắt buộc khai báo throws.
 */
public class AuctionExisted extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /**
     * Mục đích: Khởi tạo ngoại lệ với thông báo lỗi.
     * Lý do: Thông báo được gửi về Client qua Response.getMessage().
     * Triển khai: Truyền message lên constructor của RuntimeException.
     */

    public AuctionExisted(String message) {
        super(message);
    }
}