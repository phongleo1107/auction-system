# Hướng dẫn Agent cho Online Auction System

## Nguồn tài liệu chính thức (Notion & Docs)

- **Link Notion:** https://app.notion.com/p/H-ng-d-n-BTL-426855ae04f28075a268f9e9250058b4
- **Page ID:** `426855ae04f28075a268f9e9250058b4`
- **Tài liệu kỹ thuật nội bộ:** Đọc `docs/packages.md`, `docs/api-design.md`, `docs/lock-ordering.md` và `TIEN_DO.md` trước khi thiết kế hoặc sửa code.
- **Quy tắc bắt buộc:** Trước khi triển khai task, đối chiếu yêu cầu giao diện/luồng màn hình trên trang Notion (qua Notion MCP nếu đã kết nối) và kiểm tra phạm vi file được giao trong `TIEN_DO.md`.

## Context nhanh

- Dự án BTL Java 17, Maven, JavaFX 21, TCP Socket + JSON (`Gson`), lưu trữ **MySQL qua JDBC** (`Jdbc*Dao` + `DatabaseConnection`, cấu hình bằng `.env` / `docker-compose.yml` + `src/main/resources/sql/schema.sql`; vẫn giữ `InMemory*Dao` cho unit test); package gốc là `com.team.auction`.
- Hiện tại dự án đang ở dạng khung xương (skeleton) với các hàm `TODO` ném `UnsupportedOperationException("TODO: ...")`.
- Client và Server chỉ giao tiếp qua `protocol/` (NDJSON: 1 dòng = 1 JSON object), tuyệt đối không dùng Java `ObjectInputStream`/`ObjectOutputStream`.

## Quy tắc làm việc

1. Có thể đọc toàn bộ codebase để hiểu luồng và tìm phụ thuộc.
2. Chỉ sửa file thuộc phạm vi được giao cho thành viên đang yêu cầu. Nếu cần sửa chéo, dừng ở đề xuất API/payload để owner thực hiện.
3. Tuân thủ đúng luật phụ thuộc trong `docs/packages.md` và thứ tự mua khóa trong `docs/lock-ordering.md` (`L2 User -> L1 Auction -> L2 User -> L3 ClientHandler`).
4. Không tạo dữ liệu mẫu giả ở Client để che chức năng chưa xong; dữ liệu mẫu đặt tập trung tại `bootstrap/DataSeeder.java`.
5. Mọi class, constructor và phương thức công khai mới/được sửa sử dụng Javadoc tiếng Việt ngắn gọn theo mẫu **Mục tiêu – Lý do – Triển khai**.

## Bản đồ code

| Khu vực | Nội dung |
|---|---|
| `bootstrap/`, `config/`, `security/`, `util/` | `DataSeeder`, `AppConfig`, `PasswordEncoder`, `JsonHelper`, `MoneyHelper` |
| `model/entity/`, `model/enums/`, `model/exception/`, `model/factory/`, `model/observer/` | Domain model (`User`, `Item`, `Auction`, `BidTransaction`, `AutoBid`), Factory và Observer |
| `persistence/dao/` & `persistence/db/` | `DatabaseConnection`, interface `*Dao`, `Jdbc*Dao` (MySQL) và `InMemory*Dao` (test) |
| `service/`, `controller/` | `UserManager`, `ItemManager`, `AuctionManager`, `BidManager` và Server Controllers |
| `protocol/`, `server/` | `ActionType`, `Request`, `Response`, `ServerMain`, `RequestRouter`, `Session`, `ClientHandler`, `AuctionEventManager` |
| `client/`, `resources/fxml/`, `resources/css/` | JavaFX Client (`ClientApp`, `ClientModel`, `ServerConnection`, 7 Controllers, FXML + `style.css`) |
| `src/test/java/com/team/auction/` | `SkeletonTest`, `BacklogTodoTest` và unit/integration test |
