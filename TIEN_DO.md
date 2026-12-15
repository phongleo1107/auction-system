# TIEN_DO – Phân Công Công Việc Mới (MySQL + JDBC & Hoàn Thiện Hệ Thống)

Ưu tiên hoàn thành độc lập trong phạm vi package/file của từng thành viên. Trước khi sửa đổi API công khai, schema SQL hoặc protocol liên quan đến thành viên khác, cần thống nhất hợp đồng dữ liệu trước.

---

## 1. Nguyễn Văn Toàn – Model, Cấu hình DB & SQL Schema

### Công việc tổng quan

Mở rộng tầng `model/` theo danh mục sản phẩm mới và xây dựng bộ cấu hình khởi tạo **MySQL Schema (`src/main/resources/sql/schema.sql`)**, **`docker-compose.yml`**, **`.env.example`** tương tự cấu trúc dự án tham chiếu (`MySQL + JDBC`).

### Output rõ ràng

- `ItemCategory`, `ItemFactory`, `Item` và `AutoBid` cập nhật đầy đủ thuộc tính mới.
- `src/main/resources/sql/schema.sql`, `docker-compose.yml` và `.env.example` khởi tạo database MySQL (`users`, `items`, `auctions`, `bid_transactions`, `auto_bids`).
- `AppConfig` bổ sung đọc thông số kết nối MySQL (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`).

### Công việc cần làm

- [ ] Bổ sung thêm các loại sản phẩm (`FASHION`, `COLLECTIBLE`) vào `ItemCategory` & `ItemFactory` (khớp với danh mục đang liệt kê trên frontend).
- [ ] Bổ sung trường `imageUrl` trên `Item` và trường `step` trên `AutoBid` để lưu trữ/đồng bộ xuống MySQL.
- [ ] Tạo `src/main/resources/sql/schema.sql` (bảng `items` dùng các cột chung + cột `attributes` `JSON` + `image_url`; `auto_bids` có `step`; `DECIMAL(18,2)` cho tiền tệ), `docker-compose.yml` và `.env.example` cho MySQL; bổ sung cấu hình đọc biến môi trường DB vào `AppConfig`.
- [ ] Cập nhật `DataSeeder` seed dữ liệu idempotent vào MySQL.

---

## 2. Lê Hải Phong – Tầng JDBC DAO (MySQL) & Đồng Bộ Dữ Liệu

### Công việc tổng quan

Xây dựng tầng kết nối & lưu trữ **MySQL qua JDBC** (`persistence/db/` + `Jdbc*Dao` triển khai các interface `*Dao`), đồng bộ toàn bộ giao dịch đặt giá, thanh toán và trạng thái phiên xuống MySQL.

### Output rõ ràng

- `pom.xml` tích hợp `com.mysql:mysql-connector-j`.
- `persistence/db/DatabaseConnection.java` quản lý kết nối JDBC tới MySQL từ cấu hình `AppConfig` / `.env`.
- Bộ `JdbcUserDao`, `JdbcItemDao`, `JdbcAuctionDao`, `JdbcBidTransactionDao`, `JdbcAutoBidDao` triển khai `*Dao` dùng `PreparedStatement` (giữ `InMemory*Dao` cho unit test nhanh).

### Công việc cần làm

- [x] Thêm dependency `mysql-connector-j` vào `pom.xml` và xây dựng `persistence/db/DatabaseConnection.java` (mở connection an toàn theo từng thao tác/pool, không dùng chung 1 `Connection` static giữa các luồng).
- [x] Triển khai `JdbcUserDao`, `JdbcItemDao`, `JdbcAuctionDao`, `JdbcBidTransactionDao`, `JdbcAutoBidDao` thay thế `InMemory*Dao` mặc định trong các Manager khi chạy Server (giữ `InMemory*Dao` cho unit test).
- [x] Bổ sung gọi `save/update` xuống MySQL sau mọi thao tác mutate Entity (`BidManager`: `tryReserve`, `release`, `placeBid`, `OUTBID`; `AuctionManager`: `addRevenue`, chuyển trạng thái phiên, `payAuction`, `forfeitAuction`) và bọc Transaction khi đặt giá.
- [x] Bổ sung kiểm thử tích hợp xác minh dữ liệu bền vững trên MySQL.

---

## 3. Vũ Hoàng Anh – Server Routing, Socket & Khởi Tạo DB

### Công việc tổng quan

Hoàn thiện `ClientHandler`, mở rộng `ActionType`/`RequestRouter` cho luồng thanh toán – bỏ nhận hàng và tích hợp khởi tạo DB khi `ServerMain` khởi động.

### Output rõ ràng

- `ClientHandler` an toàn đa luồng khi ghi/đóng Socket.
- `ActionType` và `RequestRouter` hỗ trợ đầy đủ `PAY_AUCTION`, `FORFEIT_AUCTION`.
- `ServerMain` kiểm tra kết nối MySQL và chạy `DataSeeder` khi khởi động.

### Công việc cần làm

- [x] Sửa `ClientHandler.out` thêm từ khóa `volatile` để đảm bảo an toàn giữa `send()` và `close()`.
- [x] Bổ sung `ActionType` (`PAY_AUCTION`, `FORFEIT_AUCTION`) và đăng ký route `AuthLevel.USER` trong `RequestRouter`.
- [x] Kiểm tra khởi tạo kết nối MySQL (`DatabaseConnection`) và `DataSeeder` khi `ServerMain` khởi động.

---

## 4. Nguyễn Đình Tú – Client JavaFX, Tối Ưu UI & Video Demo

### Công việc tổng quan

Khắc phục triệt để lỗi đơ UI khi nhận nhiều push, kết nối các luồng API mới (`PAY_AUCTION`, `FORFEIT_AUCTION`, `imageUrl`, lên lịch phiên, thuộc tính Item đầy đủ) và quay video demo.

### Output rõ ràng

- `BiddingController` render mượt `AreaChart` và thanh toán/bỏ nhận hàng qua API Server thật.
- `SellerDashboardController` hỗ trợ đầy đủ thuộc tính `Item`, lên lịch tạo phiên (`startTime`, `endTime`) và đồng bộ `imageUrl` qua Server.
- Video demo hoàn chỉnh (4–6 phút) gắn link vào `README.md`.

### Công việc cần làm

- [ ] Sửa `BiddingController.onBidPlacedPush` / `refreshChartAndHistoryViews` để không vẽ lại toàn bộ `AreaChart` ở mỗi push (tránh đơ UI khi nhận nhiều `BID_PLACED`).
- [ ] Kết nối `handlePayWinner()` và `handleForfeitWinner()` với API thật trên Server (`PAY_AUCTION`, `FORFEIT_AUCTION`) thay vì đổi trạng thái giả lập cục bộ.
- [ ] Đồng bộ form tạo `Item` & đặt giá khớp toàn bộ `attributes` của Toàn; bổ sung chọn lịch tạo phiên (`startTime`, `endTime`) ở `SellerDashboardController`; dùng `imageUrl` từ Server thay cho `localItemImages`.
- [ ] Quay video demo hệ thống (4–6 phút) và cập nhật link vào `README.md`.
