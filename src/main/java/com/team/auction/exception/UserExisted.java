package com.team.auction.exception;

/**
 * Mục đích: Ngoại lệ báo hiệu tên người dùng đã tồn tại khi đăng ký tài khoản mới.
 * Lý do: Cho phép tầng service từ chối đăng ký trùng tên và tầng network chuyển thông báo lỗi cho Client.
 * Triển khai: Kế thừa Exception (checked exception), nên các phương thức gọi phải khai báo throws hoặc xử lý.
 */
public class UserExisted extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Mục đích: Khởi tạo ngoại lệ với thông báo lỗi.
     * Lý do: Thông báo được gửi về Client qua Response.getMessage().
     * Triển khai: Truyền message lên constructor của Exception.
     *
     * @param message thông báo mô tả lỗi, hiển thị cho người dùng
     */
    public UserExisted(String message) {
        super(message);
    }
}