# Package Map — Auction System

Tài liệu mô tả vai trò từng package trong `src/main/java/com/team/auction/**` và quy tắc phụ thuộc (kiến trúc phân tầng, lưu trữ MySQL qua JDBC).

---

## 1. Sơ đồ phụ thuộc (cho phép)

```mermaid
flowchart TB
    BS["bootstrap"] -->|"seed"| SV["service"]
    SV_NET["server"] <-->|"JSON"| CL["client"]
    SV_NET -->|"điều phối"| CT["controller"]
    CT -->|"gọi"| SV
    SV -->|"truy vấn"| PS["persistence.dao (Jdbc*Dao) & persistence.db"]
    PS <-->|"JDBC"| DB[("MySQL")]
    PS -->|"trả về"| MD["model"]
    SV -->|"dùng"| MD
    SV & CL & CT -->|"dùng chung"| LEAF["Leaf: protocol, security, config, util"]
```

Luật phụ thuộc:
- `model.*` KHÔNG import `service`, `persistence`, `server`, `client`. Entity phải thuần.
- `persistence.dao` chỉ phụ thuộc `model`. KHÔNG gọi ngược `service`.
- `service` là tầng điều phối nghiệp vụ, mua lock đúng thứ tự và gọi `persistence.dao`.
- `server` và `client` giao tiếp **chỉ** qua `protocol` (JSON Request/Response). Không share object Java qua `ObjectStream`.
- `util`, `security`, `config`, `protocol` là leaf — không phụ thuộc ngược các tầng trên.

---

## 2. Sơ đồ quan hệ Class theo tầng

### Server, Controller, Service & DAO

```mermaid
flowchart LR
    SM["ServerMain"] -->|"nhận kết nối"| CH["ClientHandler"]
    CH -->|"định tuyến"| RR["RequestRouter"]
    RR -->|"gọi"| CT["Controllers\n(User, Auction, Bid, Admin)"]

    CT -->|"gọi"| UM["UserManager"]
    CT -->|"gọi"| IM["ItemManager"]
    CT -->|"gọi"| AM["AuctionManager"]
    CT -->|"gọi"| BM["BidManager"]

    UM -->|"lưu"| UDAO["UserDao"]
    IM -->|"lưu"| IDAO["ItemDao"]
    AM -->|"lưu"| ADAO["AuctionDao"]
    BM -->|"lưu"| BDAO["BidTransactionDao / AutoBidDao"]

    AM & BM -.->|"notify"| AEM["AuctionEventManager"]
    AEM -->|"push"| CH
```

### Client JavaFX

```mermaid
flowchart LR
    APP["ClientApp"] -->|"mở màn hình"| UI["7 FXML Controllers"]
    UI -->|"đọc/ghi state"| CM["ClientModel"]
    CM -->|"gửi/nhận"| SC["ServerConnection"]
    SC <-->|"NDJSON"| PR["protocol"]
```

---

## 3. Chi tiết từng package

- `com.team.auction.bootstrap` (`DataSeeder`): *(Đã xong)* Insert dữ liệu mẫu (`admin`, `alice`, `bob`, 3 item, 3 auction) lúc server start nếu chưa có dữ liệu (idempotent).
- `com.team.auction.config` (`AppConfig`): *(Đã xong)* Hằng số & cấu hình (`SERVER_PORT`, `SERVER_MAX_THREADS`, `SNIPING_THRESHOLD_SECONDS`, `SNIPING_EXTENSION_SECONDS`, `LIFECYCLE_TICK_SECONDS`).
- `com.team.auction.protocol` (`ActionType`, `Request`, `Response`, `ResponseStatus`): *(Đã xong)* Schema JSON giữa client và server.
- `com.team.auction.security` (`PasswordEncoder`): *(Đã xong)* Hash + verify mật khẩu (SHA-256 + salt).
- `com.team.auction.util` (`AppLogger`, `IdGenerator`, `JsonHelper`, `MoneyHelper`): *(Đã xong)* Helper thuần dùng chung cho cả server và client.
- `com.team.auction.model.entity` (`Entity`, `User`, `Item`, `Electronics`, `Art`, `Vehicle`, `Fashion`, `Collectible`, `OtherItem`, `Auction`, `AutoBid`, `BidTransaction`): *(Đã xong)* Domain objects & invariants dùng `BigDecimal` cùng phương thức đa hình trên `Item`.
- `com.team.auction.model.enums` (`AuctionStatus`, `BidStatus`, `ItemCategory`, `ItemCondition`, `Role`, `UserStatus`): *(Đã xong)* Enum domain.
- `com.team.auction.model.exception`: *(Đã xong)* Domain exceptions (`AuctionException` và các subclass).
- `com.team.auction.model.factory` (`ItemFactory`): *(Đã xong)* Factory Method tạo subclass `Item`.
- `com.team.auction.model.observer` (`AuctionObserver`): *(Đã xong)* Interface Observer cho sự kiện phiên đấu giá.
- `com.team.auction.persistence.dao` & `persistence.db`: Interface `*Dao`, `DatabaseConnection` (JDBC MySQL đọc từ `AppConfig`/`.env`), bộ `Jdbc*Dao` cho `User`, `Item`, `Auction`, `BidTransaction`, `AutoBid` (và giữ `InMemory*Dao` cho unit test nhanh).
- `src/main/resources/sql/schema.sql` & `docker-compose.yml`: Script khởi tạo bảng MySQL (`users`, `items`, `auctions`, `bid_transactions`, `auto_bids`) và container MySQL.
- `com.team.auction.service` (`UserManager`, `ItemManager`, `AuctionManager`, `BidManager`): *(Đã xong)* Tầng nghiệp vụ (tất cả hỗ trợ Singleton + tiêm DAO qua setter để unit test).
- `com.team.auction.controller` (`UserController`, `AuctionController`, `BidController`, `AdminController`, `ControllerHelper`): *(Đã xong)* Adapter mỏng nhận `Request`, xác thực `Session`, gọi `service` và trả `Response` kèm DTO an toàn (ẩn `passwordHash`/`passwordSalt`).
- `com.team.auction.server` (`ServerMain`, `ClientHandler`, `RequestRouter`, `Session`, `command/*`, `observer/AuctionEventManager`): *(Đã xong phần lõi)* `Session`, `ClientHandler` (NDJSON), `AuctionEventManager` đã xong; `RequestRouter` đăng ký các action server-side và `ServerMain` khởi động `startLifecycleScheduler()`.
- `com.team.auction.client` (`Launcher`, `ClientApp`, `controller/*`, `model/ClientModel`, `network/ServerConnection`, `util/*`): *(Đang triển khai trên nhánh `dev/tu`)* Giao diện JavaFX & kết nối client.
