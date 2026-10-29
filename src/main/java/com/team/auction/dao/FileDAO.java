package com.team.auction.dao;

import java.io.IOException;

/**
 * Mục đích: Lưu trữ và khôi phục đối tượng dữ liệu thông qua tệp tin nhị phân bằng Java Serialization.
 * Lý do: Đảm bảo dữ liệu hệ thống được lưu lại sau khi tắt server mà không cần cấu hình hệ CSDL phức tạp.
 * Triển khai: Dùng ObjectOutputStream ghi đối tượng Serializable ra file và ObjectInputStream đọc lại.
 */
public class FileDAO {

  /**
   * Mục đích: Ghi một đối tượng Serializable xuống tệp nhị phân.
   * Lý do: Lưu trạng thái dữ liệu (danh sách phiên, tài khoản) an toàn ra đĩa.
   * Triển khai: Mở FileOutputStream bọc bởi ObjectOutputStream và gọi writeObject(data).
   */
  public void save(String filePath, Object data) throws IOException {
    // TODO: Sinh viên tự cài đặt:
    // 1. Kiểm tra filePath và data không được null
    // 2. Tạo thư mục cha nếu chưa tồn tại
    // 3. Mở FileOutputStream và ObjectOutputStream ghi data xuống tệp (sử dụng try-with-resources)
    throw new UnsupportedOperationException("TODO: Cài đặt save()");
  }

  /**
   * Mục đích: Đọc một đối tượng Serializable từ tệp tin nhị phân.
   * Lý do: Nạp lại trạng thái hệ thống khi Server khởi động lại.
   * Triển khai: Mở FileInputStream bọc bởi ObjectInputStream và gọi readObject().
   */
  public Object load(String filePath) throws IOException, ClassNotFoundException {
    // TODO: Sinh viên tự cài đặt:
    // 1. Kiểm tra filePath không null và file có tồn tại
    // 2. Mở FileInputStream và ObjectInputStream đọc object lên (sử dụng try-with-resources)
    // 3. Trả về đối tượng vừa đọc
    throw new UnsupportedOperationException("TODO: Cài đặt load()");
  }
}
