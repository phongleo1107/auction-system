# Sơ Đồ & Dàn Ý Thuyết Trình – Phần Nguyễn Văn Toàn

**Phạm vi phụ trách:** `model/` (`entity`, `enums`, `exception`, `factory`, `observer`), `config/AppConfig`, `security/PasswordEncoder`, `bootstrap/DataSeeder`, `src/main/resources/sql/schema.sql`, `docker-compose.yml`, `.env.example`.

---

## 1. Sơ đồ Class Diagram Tổng Thể (Phần Nguyễn Văn Toàn)

```mermaid
classDiagram
    class Entity {
        <<abstract>>
        #String id
        #LocalDateTime createdAt
        +getId() String
        +equals(Object) boolean
        +hashCode() int
    }

    class User {
        -volatile String username
        -String passwordHash
        -String passwordSalt
        -volatile Role role
        -volatile UserStatus status
        -BigDecimal balance
        -BigDecimal revenue
        +tryReserve(BigDecimal) boolean
        +release(BigDecimal) void
        +addRevenue(BigDecimal) void
        +checkPassword(String) boolean
        +isActive() boolean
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

    class AuctionObserver {
        <<interface>>
        +onBidPlaced(Auction, BidTransaction) void
        +onAuctionExtended(Auction, LocalDateTime) void
        +onAuctionClosed(Auction) void
    }

    class Auction {
        -transient volatile ReentrantLock lock
        -String itemId
        -String sellerId
        -BigDecimal startingPrice
        -volatile BigDecimal currentPrice
        -BigDecimal minBidStep
        -volatile String currentWinnerId
        -volatile int totalBids
        -LocalDateTime startTime
        -volatile LocalDateTime endTime
        -volatile AuctionStatus status
        +placeBid(String, BigDecimal) BidTransaction
        +extend(int) void
        +minNextBid() BigDecimal
        +getSnapshot() Snapshot
        +isInSnipingWindow(int) boolean
        +transitionTo(AuctionStatus) void
    }

    class Snapshot {
        <<record>>
        +BigDecimal currentPrice
        +String currentWinnerId
        +int totalBids
        +LocalDateTime endTime
        +BigDecimal minNextBid
    }

    class AuctionStatus {
        <<enumeration>>
        PENDING
        RUNNING
        FINISHED
        PAID
        CANCELED
    }

    class BidTransaction {
        -String auctionId
        -String bidderId
        -BigDecimal amount
        -LocalDateTime bidTime
        -volatile BidStatus status
    }

    class BidStatus {
        <<enumeration>>
        VALID
        OUTBID
        REJECTED
    }

    class AutoBid {
        -String auctionId
        -String bidderId
        -volatile BigDecimal maxAmount
        -volatile BigDecimal step
        -volatile boolean active
        +rehydrate(...) AutoBid
    }

    class Item {
        <<abstract>>
        #String name
        #String description
        #String sellerId
        #BigDecimal startingPrice
        #ItemCategory category
        #ItemCondition condition
        #volatile String imageUrl
        +getSpecificAttributes()* Map
        +getSpecificationSummary()* String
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

    class ItemCondition {
        <<enumeration>>
        NEW
        LIKE_NEW
        USED
    }

    class Electronics {
        -String brand
        -String model
        -int warrantyMonths
        +getSpecificAttributes() Map
        +getSpecificationSummary() String
    }

    class Art {
        -String artist
        -int yearCreated
        -String medium
        +getSpecificAttributes() Map
        +getSpecificationSummary() String
    }

    class Vehicle {
        -String make
        -String model
        -int year
        -int mileageKm
        +getSpecificAttributes() Map
        +getSpecificationSummary() String
    }

    class Fashion {
        -String brand
        -String size
        -String material
        +getSpecificAttributes() Map
        +getSpecificationSummary() String
    }

    class Collectible {
        -String origin
        -int year
        -String rarity
        +getSpecificAttributes() Map
        +getSpecificationSummary() String
    }

    class OtherItem {
        +getSpecificAttributes() Map
        +getSpecificationSummary() String
    }

    class ItemFactory {
        +ATTR_BRAND String
        +ATTR_MODEL String
        +ATTR_WARRANTY_MONTHS String
        +ATTR_ARTIST String
        +ATTR_YEAR_CREATED String
        +ATTR_MEDIUM String
        +ATTR_MAKE String
        +ATTR_YEAR String
        +ATTR_MILEAGE_KM String
        +ATTR_SIZE String
        +ATTR_MATERIAL String
        +ATTR_ORIGIN String
        +ATTR_RARITY String
        +createItem(...) Item
        +getSupportedAttributeKeys(ItemCategory) List
    }

    class PasswordEncoder {
        +generateSalt() String
        +hash(String, String) String
        +verify(String, String, String) boolean
    }

    class AppConfig {
        +SERVER_PORT int
        +SNIPING_THRESHOLD_SECONDS int
        +SNIPING_EXTENSION_SECONDS int
        +getDbUrl() String
        +getStorageMode() String
    }

    class DataSeeder {
        +run() void
        +loadTableDdlStatements() List
    }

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

    User --> Role : role
    User --> UserStatus : status
    User ..> PasswordEncoder : SHA-256 + salt

    Item --> ItemCategory : category
    Item --> ItemCondition : condition
    ItemFactory ..> Item : creates

    Auction "1" --> "1" Item : itemId
    Auction --> AuctionStatus : status
    Auction ..> Snapshot : getSnapshot()
    Auction "1" *-- "*" BidTransaction : auctionId
    BidTransaction --> BidStatus : status
    Auction "1" *-- "*" AutoBid : auctionId
    AuctionObserver ..> Auction : observes

    DataSeeder ..> User : seeds
    DataSeeder ..> ItemFactory : creates items
    DataSeeder ..> Auction : seeds
    AppConfig ..> Auction : Anti-Sniping config
```

---

## 2. Cây Kế Thừa Ngoại Lệ Nghiệp Vụ (`model/exception`)

```mermaid
classDiagram
    class RuntimeException
    class AuctionException
    class AuctionClosedException
    class AuctionExisted
    class AuthenticationException
    class IllegalAuctionStateException
    class InsufficientBalanceException
    class InvalidBidException
    class UserExisted
    class UserNotFoundException

    RuntimeException <|-- AuctionException
    AuctionException <|-- AuctionClosedException
    AuctionException <|-- AuctionExisted
    AuctionException <|-- AuthenticationException
    AuctionException <|-- IllegalAuctionStateException
    AuctionException <|-- InsufficientBalanceException
    AuctionException <|-- InvalidBidException
    AuctionException <|-- UserExisted
    AuctionException <|-- UserNotFoundException
```

---

## 3. Luồng Khởi Tạo Hạ Tầng MySQL & Seed Dữ Liệu (`DataSeeder`)

```mermaid
flowchart LR
    ENV[".env / AppConfig"] --> DC["docker-compose.yml (MySQL 8.0)"]
    SQL["schema.sql (5 bảng)"] --> DB[("MySQL auction_db")]
    DC --> DB
    DS["DataSeeder.run() (synchronized)"] -->|"1. Tự tạo bảng nếu thiếu"| DB
    DS -->|"2. Kiểm tra count() idempotent"| DB
    DS -->|"3. Băm mật khẩu"| PE["PasswordEncoder (SHA-256 + Salt)"]
    DS -->|"4. Khởi tạo Item đa hình"| IF["ItemFactory (6 danh mục)"]
    PE --> TX["Transaction JDBC"]
    IF --> TX
    TX -->|"5. Seed admin, alice, bob + 3 item + 3 auction"| DB
```

---

## 4. Dàn Ý Thuyết Trình Nhanh (2–3 Phút Theo Thang Điểm)

| Tiêu chí chấm | Ý chính cần nói khi thuyết trình | Minh chứng trong code |
|---|---|---|
| **B01 – Lớp & Kế thừa** | Toàn bộ Domain kế thừa từ `Entity` (`id` tự sinh, `createdAt`, `equals/hashCode`); `Item` có 6 lớp con; ngoại lệ kế thừa từ `AuctionException`. | `Entity`, `Item` -> `Electronics`, `Art`, `Vehicle`, `Fashion`, `Collectible`, `OtherItem`; 9 lớp `exception/` |
| **B02 – 4 tính chất OOP** | **Đóng gói** (validate tiền dương, `BigDecimal`, ẩn hash/salt ở `toString`); **Trừu tượng** (`Entity`, `Item`, `AuctionObserver`); **Kế thừa**; **Đa hình** (gọi `getSpecificAttributes()` và `getSpecificationSummary()` qua `Item` không cần `instanceof`). | `Item.java` + 6 lớp con + `ItemFactoryTest.testPolymorphicItemAttributesAndSummary()` |
| **B03 – Design Pattern** | **Factory Method** (`ItemFactory`) tách logic khởi tạo & chốt hợp đồng khóa `ATTR_*`; **Observer** (`AuctionObserver`) tách lõi đấu giá khỏi cơ chế push mạng. | `ItemFactory.java`, `AuctionObserver.java` |
| **B06 – Lỗi & Ngoại lệ** | Gom toàn bộ lỗi nghiệp vụ dưới `AuctionException` (`RuntimeException`) để tầng Controller bắt chung và trả JSON `ERROR` nhất quán. | 9 lớp trong `model/exception/` |
| **B07 – Đồng thời (Concurrency)** | `Auction` dùng `ReentrantLock` (`transient volatile`, tự phục hồi sau JSON) + `getSnapshot()` tránh đọc lệch; `User` dùng `synchronized` cho ví (`tryReserve`/`release`/`addRevenue`) và `volatile` cho `status`/`role`; `DataSeeder` `synchronized` + Transaction. | `Auction.java`, `User.java`, `DataSeeder.java` |
| **N1, N2, N4 – Nâng cao** | `AutoBid` hỗ trợ `step` tùy chọn; `Auction` hỗ trợ Anti-Sniping (`isInSnipingWindow` + `extend`); bảo mật SHA-256 + salt 16 byte so sánh hằng thời gian; Docker MySQL 8.0 + `schema.sql` 5 bảng `DECIMAL(18,2)` + `JSON`. | `AutoBid.java`, `Auction.java`, `PasswordEncoder.java`, `schema.sql`, `docker-compose.yml` |
