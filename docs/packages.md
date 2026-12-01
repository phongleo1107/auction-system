# Package Map — Auction System

Tài liệu mô tả vai trò từng package trong `src/main/java/com/team/auction/**` và quy tắc phụ thuộc (kiến trúc phân tầng, lưu trữ In-Memory).

---

## 1. Sơ đồ phụ thuộc (cho phép)

```text
       ┌────────────┐
       │ bootstrap  │  seed dữ liệu mẫu lúc start
       └─────┬──────┘
             ▼
   ┌──────────────────┐        ┌──────────────────┐
   │      server      │◄──────►│      client      │
   │ (ClientHandler,  │protocol│ (JavaFX UI +     │
   │  RequestRouter)  │ (JSON) │  ServerConnection)│
   └────┬─────────────┘        └────┬─────────────┘
        │                            │
        ▼                            ▼
   ┌──────────┐                ┌──────────────┐
   │controller│                │ client.model │
   └────┬─────┘                └──────────────┘
        ▼
   ┌──────────┐
   │ service  │
   └────┬─────┘
        ▼
   ┌──────────┐   ┌────────────┐   ┌──────────┐
   │  model   │◄──│persistence │   │ protocol │
   │  (entity,│   │   (dao)    │   │ (Request,│
   │  enums,  │   └────────────┘   │ Response,│
   │  excep…) │                    │ Action)  │
   └──────────┘                    └──────────┘
        ▲
        │
   ┌──────────┐   ┌──────────┐   ┌──────────┐
   │ security │   │  config  │   │   util   │
   └──────────┘   └──────────┘   └──────────┘
```

Luật phụ thuộc:
- `model.*` KHÔNG import `service`, `persistence`, `server`, `client`. Entity phải thuần.
- `persistence.dao` chỉ phụ thuộc `model`. KHÔNG gọi ngược `service`.
- `service` là tầng điều phối nghiệp vụ, mua lock đúng thứ tự và gọi `persistence.dao`.
- `server` và `client` giao tiếp **chỉ** qua `protocol` (JSON Request/Response). Không share object Java qua `ObjectStream`.
- `util`, `security`, `config`, `protocol` là leaf — không phụ thuộc ngược các tầng trên.

---

## 2. Chi tiết từng package

- `com.team.auction.bootstrap` (`DataSeeder`): Insert dữ liệu mẫu (`admin`, user, item, auction) lúc server start nếu chưa có dữ liệu.
- `com.team.auction.config` (`AppConfig`): Hằng số & cấu hình (port, anti-sniping threshold/extension).
- `com.team.auction.protocol` (`ActionType`, `Request`, `Response`, `ResponseStatus`): Schema JSON giữa client và server.
- `com.team.auction.security` (`PasswordEncoder`): Hash + verify mật khẩu (SHA-256 + salt).
- `com.team.auction.util` (`AppLogger`, `IdGenerator`, `JsonHelper`, `MoneyHelper`): Helper thuần dùng chung cho cả server và client.
- `com.team.auction.model.entity` (`Entity`, `User`, `Item`, `Electronics`, `Art`, `Vehicle`, `OtherItem`, `Auction`, `AutoBid`, `BidTransaction`): Domain objects & invariants.
- `com.team.auction.model.enums` (`AuctionStatus`, `BidStatus`, `ItemCategory`, `ItemCondition`, `Role`, `UserStatus`): Enum domain.
- `com.team.auction.model.exception`: Domain exceptions (`AuctionException` và các subclass).
- `com.team.auction.model.factory` (`ItemFactory`): Factory Method tạo subclass `Item`.
- `com.team.auction.model.observer` (`AuctionObserver`): Interface Observer cho sự kiện phiên đấu giá.
- `com.team.auction.persistence.dao`: Interface `*Dao` và `InMemory*Dao` (`ConcurrentHashMap`) cho `User`, `Item`, `Auction`, `BidTransaction`, `AutoBid`.
- `com.team.auction.service` (`UserManager`, `ItemManager`, `AuctionManager`, `BidManager`): Tầng nghiệp vụ.
- `com.team.auction.controller` (`UserController`, `AuctionController`, `BidController`, `AdminController`): Adapter mỏng nhận `Request`, gọi `service`, trả `Response`.
- `com.team.auction.server` (`ServerMain`, `ClientHandler`, `RequestRouter`, `Session`, `command/*`, `observer/AuctionEventManager`): TCP JSON Server & định tuyến phân quyền.
- `com.team.auction.client` (`Launcher`, `ClientApp`, `controller/*`, `model/ClientModel`, `network/ServerConnection`, `util/*`): Giao diện JavaFX & kết nối client.
