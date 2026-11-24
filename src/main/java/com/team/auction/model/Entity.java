package com.team.auction.model;

import java.io.Serializable; //Tuần tự hóa (Serialization): Quá trình chuyển đổi toàn bộ trạng thái của một đối tượng (các giá trị thuộc tính bên trong nó) thành một chuỗi byte
import java.time.LocalDateTime;

/**
 * Mục đích: Lớp cơ sở lưu thông tin định danh và thời điểm tạo cho các đối tượng.
 * Lý do: Tái sử dụng thuộc tính chung giữa User, Item và Auction.
 * Triển khai: Implements Serializable và cung cấp id, createdAt cùng getter/setter.
 */
public class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    protected String id;
    protected LocalDateTime createdAt;

    public Entity() { //tạo mới một thực thể hoàn toàn mới mà chưa có mã định danh sẵn
        this.createdAt = LocalDateTime.now(); //tự động gán thời gian
    }

    /**
     * Mục đích: Khởi tạo Entity với mã định danh.
     * Lý do: Cho phép tạo đối tượng mới và gán id ngay từ đầu.
     * Triển khai: Gọi constructor mặc định và lưu id.
     */
    public Entity(String id) {
        this.id = id;
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Mục đích: Khởi tạo Entity với id và thời điểm tạo.
     * Lý do: Bảo toàn metadata khi đọc dữ liệu đã serialize.
     * Triển khai: Dùng thời điểm truyền vào hoặc thời điểm hiện tại nếu giá trị null.
     */
    public Entity(String id, LocalDateTime createdAt) {
        this.id = id;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    /** Mục đích: Lấy mã định danh; Lý do: Truy xuất khóa của đối tượng; Triển khai: Trả về id. */
    public String getId() {
        return id;
    }

    /** Mục đích: Cập nhật mã định danh; Lý do: Thiết lập khóa cho đối tượng; Triển khai: Gán id mới. */
    public void setId(String id) {
        this.id = id;
    }

    /** Mục đích: Lấy thời điểm tạo; Lý do: Kiểm tra metadata; Triển khai: Trả về createdAt. */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** Mục đích: Cập nhật thời điểm tạo; Lý do: Khôi phục hoặc hiệu chỉnh metadata; Triển khai: Gán createdAt mới. */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}