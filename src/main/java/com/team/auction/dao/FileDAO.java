package com.team.auction.dao;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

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
    if (filePath == null || data == null) {
      throw new IllegalArgumentException("Đường dẫn tệp và dữ liệu không được rỗng");
    }
    File file = new File(filePath);
    File parent = file.getParentFile();
    if (parent != null && !parent.exists()) {
      parent.mkdirs();
    }
    try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
      oos.writeObject(data);
    }
  }

  /**
   * Mục đích: Đọc một đối tượng Serializable từ tệp tin nhị phân.
   * Lý do: Nạp lại trạng thái hệ thống khi Server khởi động lại.
   * Triển khai: Mở FileInputStream bọc bởi ObjectInputStream và gọi readObject().
   */
  public Object load(String filePath) throws IOException, ClassNotFoundException {
    if (filePath == null) {
      throw new IllegalArgumentException("Đường dẫn tệp không được rỗng");
    }
    File file = new File(filePath);
    if (!file.exists()) {
      throw new IOException("Tệp dữ liệu không tồn tại: " + filePath);
    }
    try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
      return ois.readObject();
    }
  }
}
