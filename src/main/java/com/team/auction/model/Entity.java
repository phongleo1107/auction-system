package com.team.auction.model;

import java.io.Serializable; //Tuần tự hóa (Serialization): Quá trình chuyển đổi toàn bộ trạng thái của một đối tượng (các giá trị thuộc tính bên trong nó) thành một chuỗi byte
import java.time.LocalDateTime;

public class Entity implements Serializable {
    private static final long serialVersionUID = 1L;

    protected String id;
    protected LocalDateTime createdAt;

    public Entity() { //tạo mới một thực thể hoàn toàn mới mà chưa có mã định danh sẵn
        this.createdAt = LocalDateTime.now(); //tự động gán thời gian
    }

    public Entity(String id) {
        this.id = id;
        this.createdAt = LocalDateTime.now();
    }

    public Entity(String id, LocalDateTime createdAt) {
        this.id = id;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}