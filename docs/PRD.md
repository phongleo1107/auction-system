# PRD – Yêu cầu & Thiết kế Hệ thống Đấu giá (Sau Refactor)

---

## 1. Yêu cầu Chức năng Cốt lõi

* **F1. Quản lý Tài khoản & Phân quyền:**
  * Đăng ký, đăng nhập, đổi mật khẩu; mã hóa mật khẩu bằng `PasswordEncoder` (SHA-256 + salt).
  * Phân quyền theo `Role`: `NORMAL` (vừa mua vừa bán) và `ADMIN` (quản trị hệ thống).
  * Quản lý trạng thái tài khoản (`ACTIVE` / `BANNED`), số dư (`balance`) và doanh thu (`revenue`) với cơ chế tạm giữ/hoàn tiền nguyên tử (`User.tryReserve`, `User.release`).
* **F2. Quản lý Sản phẩm:**
  * Tạo sản phẩm thuộc đầy đủ 6 danh mục trong `ItemCategory` thông qua `ItemFactory`: `Electronics` (`ELECTRONICS`), `Art` (`ART`), `Vehicle` (`VEHICLE`), `Fashion` (`FASHION`), `Collectible` (`COLLECTIBLE`), `OtherItem` (`OTHER`).
  * Hỗ trợ tình trạng sản phẩm (`NEW`, `LIKE_NEW`, `USED`) và ảnh sản phẩm (`imageUrl`).
* **F3. Phiên đấu giá & Đặt giá Realtime:**
  * Đặt giá thủ công hợp lệ (phiên đang `RUNNING`, người đặt không phải người bán, số dư đủ, giá >= giá hiện tại + bước nhảy tối thiểu).
  * **Auto-Bid:** người mua đặt mức giá tối đa (`AutoBid`, tùy chọn `step`), hệ thống tự động giải quyết cạnh tranh an toàn đa luồng.
  * **Thanh toán & Bỏ nhận hàng:** người thắng xác nhận thanh toán (`PAY_AUCTION` → `PAID`, cộng doanh thu người bán) hoặc bỏ nhận hàng (`FORFEIT_AUCTION` → `CANCELED`, chịu phạt 40% giá khởi điểm).
  * **Realtime Push:** `AuctionEventManager` đẩy sự kiện `BID_PLACED`, `AUCTION_EXTENDED`, `AUCTION_CLOSED`, `FORCE_LOGOUT` qua NDJSON tới các Client đang theo dõi.
* **F4. Vòng đời Phiên tự động & Anti-Sniping:**
  * State Machine tự động chuyển trạng thái: `PENDING` ➔ `RUNNING` ➔ `FINISHED` / `PAID` / `CANCELED`.
  * **Anti-Sniping:** tự động gia hạn thêm `SNIPING_EXTENSION_SECONDS` (60s) nếu có bid hợp lệ trong `SNIPING_THRESHOLD_SECONDS` (30s) cuối.
* **F5. Quản trị (Admin Panel):**
  * Xem/tìm kiếm danh sách người dùng, khóa hoặc mở khóa tài khoản (`BAN_USER` / `UNBAN_USER`).
  * Xem/tìm kiếm phiên đấu giá và đóng cưỡng bức phiên (`ADMIN_CLOSE_AUCTION`).
* **F6. Đồng thời & Lưu trữ Bền vững (MySQL + JDBC):**
  * Lưu trữ bền vững trong **MySQL** thông qua tầng DAO JDBC (`persistence/db/DatabaseConnection` + `Jdbc*Dao` dùng `PreparedStatement` & transaction), khởi tạo schema qua `src/main/resources/sql/schema.sql` và `docker-compose.yml` (cấu hình qua `.env`). Vẫn giữ `InMemory*Dao` phục vụ unit test độc lập.
  * Tuân thủ thứ tự khóa `L2(User) ➔ L1(Auction) ➔ L2(User prev) ➔ L3(ClientHandler)` và `Auction.getSnapshot()` để chống lost update, đọc lệch trạng thái và deadlock.

---

## 2. Kiến trúc Tổng quan (Client – Server NDJSON)

```mermaid
flowchart LR
    subgraph Client ["Client (JavaFX)"]
        UI["FXML + CSS + Controllers"]
        CM["ClientModel (State & Push)"]
        SC["ServerConnection (TCP NDJSON)"]
    end

    subgraph Protocol ["Protocol (JSON)"]
        PR["ActionType / Request / Response"]
    end

    subgraph Server ["Server Backend"]
        SM["ServerMain & ClientHandler"]
        RR["RequestRouter (AuthLevel + Session)"]
        CT["Controllers (User/Auction/Bid/Admin)"]
        SV["Services (User/Item/Auction/BidManager)"]
        OB["AuctionEventManager (Observer)"]
        DAO["Jdbc*Dao (MySQL / JDBC)"]
        DB[("MySQL Database\n(schema.sql / Docker)")]
        MD["Model (Entity/Enums/Factory)"]
    end

    UI --> CM
    CM --> SC
    SC <==>|TCP Socket JSON| SM
    SC --> PR
    SM --> PR
    SM --> RR
    RR --> CT
    CT --> SV
    SV --> DAO
    DAO <-->|JDBC| DB
    SV --> MD
    DAO --> MD
    SV --> OB
    OB -->|Push Event| SM
```

---

## 3. Sơ đồ Lớp Chi tiết (Class Diagram)

```mermaid
classDiagram
    class Entity {
        <<abstract>>
        #String id
        #LocalDateTime createdAt
        +getId() String
    }

    class Role {
        <<enumeration>>
        NORMAL
        ADMIN
    }

    class UserStatus {
        <<enumeration>>
        ACTIVE
        BANNED
    }

    class User {
        -String username
        -String passwordHash
        -String passwordSalt
        -String email
        -String fullName
        -Role role
        -UserStatus status
        -BigDecimal balance
        -BigDecimal revenue
        +tryReserve(BigDecimal) boolean
        +release(BigDecimal) void
        +addRevenue(BigDecimal) void
        +isActive() boolean
    }

    class ItemCategory {
        <<enumeration>>
        ELECTRONICS
        ART
        VEHICLE
        FASHION
        COLLECTIBLE
        OTHER
    }

    class Item {
        <<abstract>>
        #String name
        #String description
        #String sellerId
        #BigDecimal startingPrice
        #ItemCategory category
        #ItemCondition condition
        #String imageUrl
        +getSpecificAttributes()* Map
        +getSpecificationSummary()* String
    }

    class Electronics {
        -String brand
        -String model
        -int warrantyMonths
    }
    class Art {
        -String artist
        -int yearCreated
        -String medium
    }
    class Vehicle {
        -String make
        -String model
        -int year
        -int mileageKm
    }
    class Fashion {
        -String brand
        -String size
        -String material
    }
    class Collectible {
        -String origin
        -int year
        -String rarity
    }
    class OtherItem

    class Auction {
        -ReentrantLock lock
        -String itemId
        -String sellerId
        -BigDecimal startingPrice
        -BigDecimal currentPrice
        -BigDecimal minBidStep
        -String currentWinnerId
        -int totalBids
        -LocalDateTime startTime
        -LocalDateTime endTime
        -AuctionStatus status
        +placeBid(String, BigDecimal) BidTransaction
        +extend(int) void
        +getSnapshot() Snapshot
        +transitionTo(AuctionStatus) void
    }

    class BidTransaction {
        -String auctionId
        -String bidderId
        -BigDecimal amount
        -LocalDateTime bidTime
        -BidStatus status
    }

    class AutoBid {
        -String auctionId
        -String bidderId
        -BigDecimal maxAmount
        -BigDecimal step
        -boolean active
    }

    class ItemFactory {
        +createItem(...) Item
    }

    class AuctionObserver {
        <<interface>>
        +onBidPlaced(Auction, BidTransaction)
        +onAuctionExtended(Auction, LocalDateTime)
        +onAuctionClosed(Auction)
    }

    User --> Role : role
    User --> UserStatus : status
    Item --> ItemCategory : category
    Entity <|-- User
    Entity <|-- Item
    Entity <|-- Auction
    Entity <|-- BidTransaction
    Entity <|-- AutoBid

    Item <|-- Electronics
    Item <|-- Art
    Item <|-- Vehicle
    Item <|-- Fashion
    Item <|-- Collectible
    Item <|-- OtherItem
    ItemFactory ..> Item : creates

    Auction "1" --> "1" Item : itemId
    User "1" <-- "*" Auction : sellerId / winnerId
    Auction "1" *-- "*" BidTransaction : auctionId
    Auction "1" *-- "*" AutoBid : auctionId
    AuctionObserver ..> Auction : observes
```

---

## 4. Mẫu Thiết kế (Design Patterns)

* **Singleton Pattern:** Áp dụng tại `UserManager`, `ItemManager`, `AuctionManager`, `BidManager` (Server) và `ClientModel` (Client).
* **Factory Method:** Áp dụng tại `ItemFactory` để khởi tạo `Electronics`, `Art`, `Vehicle`, `Fashion`, `Collectible`, `OtherItem` theo `ItemCategory`.
* **Observer Pattern:** `AuctionObserver` / `AuctionEventManager` đẩy sự kiện realtime từ tầng Service tới các `ClientHandler` đang theo dõi phiên.
* **Command Pattern:** `CommandHandler` + `AuthLevel` tại `RequestRouter` chuẩn hóa xử lý từng `ActionType` kèm kiểm tra phân quyền.
* **DAO Pattern:** Tách biệt tầng truy xuất dữ liệu qua interface `*Dao`; môi trường chạy thật dùng `Jdbc*Dao` kết nối MySQL qua JDBC (`DatabaseConnection`), còn unit test có thể tiêm `InMemory*Dao` hoặc mock.
