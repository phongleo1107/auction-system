# Online Auction System (Hệ thống Đấu giá Trực tuyến)

Dự án BTL môn Lập trình nâng cao - Mô hình Client-Server sử dụng **Java 17**, **JavaFX** và **Java Socket**.

---

## Mục tiêu Dự án
* **Mô hình:** Client - Server kết nối realtime qua Java Socket.
* **Chức năng:** Quản lý người dùng, đăng sản phẩm, đặt giá realtime, tự động đóng phiên khi hết giờ.
* **Yêu cầu bắt buộc:** Code sạch, có unit test (`JUnit 5`), xử lý đồng thời (Thread-safe) không bị lost update.

---

## Phân công Trách nhiệm
* **Nguyễn Văn Toàn (Domain / OOP):**
  * Thiết kế sơ đồ lớp và mô hình đối tượng (`model/`, `factory/`).
  * Đảm bảo tính đóng gói, kế thừa, đa hình và invariant dữ liệu.
* **Lê Hải Phong (Logic & Data Quality):**
  * Quản lý nghiệp vụ chính (`service/AuctionManager`).
  * Xử lý ngoại lệ (`exception/`) và lưu trữ tệp (`dao/FileDAO`).
* **Vũ Hoàng Anh (Server & Network):**
  * Thiết kế giao thức truyền tải (`network/protocol/`).
  * Xây dựng Server đa luồng, ClientHandler và cơ chế Broadcast (Observer).
* **Nguyễn Đình Tú (Client GUI):**
  * Thiết kế giao diện JavaFX bằng SceneBuilder (`resources/fxml/`).
  * Xây dựng Controller (`gui/controller/`) và xử lý sự kiện phía Client.

---

## Kiến trúc Tổng quan
```mermaid
graph TD
    subgraph Client ["Client (JavaFX)"]
        GUI["gui.controller"]
        NetClient["network.client"]
    end

    subgraph Protocol ["Network Protocol"]
        Proto["network.protocol (Request/Response)"]
    end

    subgraph Server ["Server Backend"]
        NetServer["network.server"]
        Service["service.AuctionManager"]
        Model["model & factory"]
        DAO["dao.FileDAO"]
    end

    GUI --> NetClient
    NetClient <==>|Socket ObjectStream| NetServer
    NetClient --> Proto
    NetServer --> Proto
    NetServer --> Service
    Service --> Model
    Service --> DAO
```

---

## Hướng dẫn Chạy Nhanh
* **Yêu cầu:** JDK 17+ và Maven 3.9+
* **Kiểm thử tự động:**
```bash
mvn -B test
```
* **Chạy ứng dụng JavaFX:**
```bash
mvn javafx:run
```

---

## Quy tắc Làm việc Nhóm
* **Branching:**
  * `main`: nhánh ổn định, chỉ nhận code đã qua kiểm thử.
  * `dev`: nhánh tích hợp, nơi gộp code của tất cả thành viên.
  * `feature/<tên-thành-viên>`: nhánh cá nhân (VD `feature/phong`, `feature/tom`, `feature/tu`, `feature/toan`).
* **Commit:** Tuân thủ Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`).
* **Pull Request:** Mọi PR vào `dev` cần ít nhất 1 thành viên review và CI xanh.
* **Bảo vệ mã nguồn:** Tất cả thành viên phải hiểu và giải thích được toàn bộ code của nhóm.

---

## Quy trình Làm việc Nhóm

```bash
git switch dev/<tên-thành-viên>   # VD: dev/phong, dev/tom, dev/tu, dev/toan
git status                         # xem trạng thái, kiểm tra có bị chậm commit không
git add .                          # chọn thay đổi sẽ được commit
git commit -m "Nội dung commit"    # lưu thay đổi
git push                           # đẩy lên nhánh của mình
```