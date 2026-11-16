# TIEN_DO.md – Kế Hoạch & Tiến Độ Tuần 2

---

## Bảng Tổng Quan Tiến Độ

| Thành viên | Mảng phụ trách | Nhiệm vụ chính Tuần 2 | Trạng thái |
| :--- | :--- | :--- | :---: |
| **Nguyễn Văn Toàn** | Domain / OOP | Ổn định Model và `ItemFactory` | 🟢 Hoàn thành |
| **Lê Hải Phong** | Logic & Data | Ổn định Service, Exception, DAO và Unit Test | 🟢 Hoàn thành phần nền |
| **Vũ Hoàng Anh** | Server & Network | Kiểm thử Socket và xử lý Request/Response | 🟡 Đang làm |
| **Nguyễn Đình Tú** | Client GUI | Kết nối GUI với `ServerConnection` | 🟢 Hoàn thành |

*Trạng thái: 🟢 Hoàn thành · 🟡 Đang làm · 🔴 Bị tắc*

---

## Nhiệm Vụ Chi Tiết Tuần 2

### 1. Nguyễn Văn Toàn (Domain / OOP)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/model/` và `src/main/java/com/team/auction/factory/`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện các lớp Model, kế thừa và đa hình — `Entity.java`, `User.java`, `Item.java`, `Bidder.java`, `Seller.java`, `Admin.java`, `Electronics.java`, `Art.java`, `Vehicle.java`.
  - [x] Hoàn thiện logic đấu giá — `Auction.java`, `BidTransaction.java`, `AuctionStatus.java`.
  - [x] Hoàn thiện `ItemFactory` — `src/main/java/com/team/auction/factory/ItemFactory.java`.
  - [x] Kiểm tra factory và luồng đặt giá — `src/test/java/com/team/auction/SkeletonTest.java`.
  - [ ] Hỗ trợ xử lý lỗi regression nếu phát sinh từ thay đổi của nhóm — các file thuộc `model/` và `factory/`.
* **Trọng tâm khi vấn đáp:** OOP, Factory Pattern và `synchronized` trong `Auction.placeBid()`.

### 2. Lê Hải Phong (Logic & Data)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/service/`, `dao/`, `exception/` và `src/test/java/com/team/auction/SkeletonTest.java`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện Singleton và nghiệp vụ — `src/main/java/com/team/auction/service/AuctionManager.java`.
  - [x] Hoàn thiện custom exception — các file trong `src/main/java/com/team/auction/exception/`.
  - [x] Phân biệt user không tồn tại và user không có quyền đặt giá — `AuctionManager.java`, `UserNotFoundException.java`, `AuthenticationException.java`.
  - [x] Hoàn thiện lưu/đọc serialization — `src/main/java/com/team/auction/dao/FileDAO.java`.
  - [x] Hoàn thiện test service, bid và serialization — `src/test/java/com/team/auction/SkeletonTest.java`.
  - [x] Đảm bảo `mvn -B test` đạt 11/11 — `pom.xml`, `SkeletonTest.java`.
  - [ ] Bổ sung test duplicate hoặc concurrency nếu còn thời gian — `SkeletonTest.java`.
* **Trọng tâm khi vấn đáp:** Singleton, `ConcurrentHashMap`, `Optional` và Java Serialization.

### 3. Vũ Hoàng Anh (Server & Network)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/network/` và `src/main/java/com/team/auction/observer/`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện khung server — `src/main/java/com/team/auction/network/server/Server.java`.
  - [x] Hoàn thiện xử lý client — `src/main/java/com/team/auction/network/server/ClientHandler.java`.
  - [x] Hoàn thiện client socket — `src/main/java/com/team/auction/network/client/ServerConnection.java`.
  - [x] Hoàn thiện gói tin — `src/main/java/com/team/auction/network/protocol/Request.java`, `Response.java`.
  - [ ] Kiểm thử `PING` qua Socket thật — tạo test trong `src/test/java/com/team/auction/` hoặc class test network riêng.
  - [ ] Kiểm thử một action nghiệp vụ: `LOGIN` hoặc `GET_AUCTIONS` — `ClientHandler.java`, `ServerConnection.java`.
  - [ ] Kiểm tra payload sai và đóng socket đúng cách — `ClientHandler.java`, `Server.java`, `ServerConnection.java`.
  - [ ] Để Observer broadcast realtime sau khi request-response cơ bản ổn định — `Observer.java`, `Subject.java`, `ClientHandler.java`.
* **Trọng tâm khi vấn đáp:** TCP Socket, ObjectStream và server đa luồng.

### 4. Nguyễn Đình Tú (Client GUI)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/gui/` và `src/main/resources/fxml/`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện giao diện — `src/main/resources/fxml/login.fxml`, `auction_list.fxml`.
  - [x] Hoàn thiện login, điều hướng và validation — `MainApp.java`, `LoginController.java`.
  - [x] Hoàn thiện validation đặt giá — `AuctionListController.java`.
  - [x] Kết nối Login hoặc `GET_AUCTIONS` với `ServerConnection.java` — `LoginController.java` hoặc `AuctionListController.java`.
  - [x] Hiển thị kết quả dựa trên `Response` thật — `LoginController.java`, `AuctionListController.java`.
  - [x] Giữ GUI khởi động ổn định sau khi tích hợp network — `MainApp.java`, các controller và FXML tương ứng.
  - [ ] Để realtime và biểu đồ sau khi hoàn thành luồng cơ bản — `AuctionListController.java`, `auction_list.fxml`.
* **Trọng tâm khi vấn đáp:** MVC JavaFX, FXML, `@FXML` và validation dữ liệu.

---

## Tiêu Chí Hoàn Thành Tuần 2

- [x] `mvn -B test` chạy xanh: 11 test, 0 failure, 0 error.
- [x] `ItemFactory` hoạt động đúng package và đúng loại sản phẩm.
- [x] Có ít nhất một luồng Request/Response chạy qua Socket thật.
- [ ] Payload sai không làm `ClientHandler` dừng bất thường.
- [x] GUI vẫn khởi động và validation không bị phá vỡ.

## Trọng Tâm Vấn Đáp Chung

- Trình bày theo format **Mục đích — Lý do — Triển khai**.
- Nắm rõ phạm vi package và phần việc của từng thành viên.
- Demo được phần đã hoàn thành, không đánh dấu hoàn thành chỉ dựa trên class/interface khung.
