# Sơ đồ Phần Phụ Trách – Nguyễn Văn Toàn
*(Phạm vi: `model/` [entity, enums, exception, factory, observer], `config/`, `security/`, `bootstrap/`, `resources/sql/schema.sql`, `docker-compose.yml`)*

> **Ghi chú đối chiếu phạm vi:**
> - `User` sử dụng `Role` (`NORMAL`, `ADMIN`) và `UserStatus` (`ACTIVE`, `BANNED`).
> - `ItemCategory` / `ItemFactory` đã đồng bộ đầy đủ 6 danh mục: `ELECTRONICS`, `ART`, `VEHICLE`, `FASHION`, `COLLECTIBLE`, `OTHER` cùng các lớp con đa hình (`getSpecificAttributes()`, `getSpecificationSummary()`).

---

## 1. Cấu trúc tổng quan & Quan hệ Model – Entity (Class Diagram)

```mermaid
classDiagram
    class Entity {
        <<abstract>>
        #String id
        #LocalDateTime createdAt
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
        -Role role
        -UserStatus status
        -BigDecimal balance
        -BigDecimal revenue
        +tryReserve(BigDecimal) boolean
        +release(BigDecimal) void
        +addRevenue(BigDecimal) void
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
        -BigDecimal currentPrice
        -BigDecimal minBidStep
        -String currentWinnerId
        -int totalBids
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
        -BidStatus status
    }

    class AutoBid {
        -String auctionId
        -String bidderId
        -BigDecimal maxAmount
        -BigDecimal step
        -boolean active
    }

    class ItemCondition {
        <<enumeration>>
        NEW
        LIKE_NEW
        USED
    }

    class AuctionStatus {
        <<enumeration>>
        PENDING
        RUNNING
        FINISHED
        PAID
        CANCELED
    }

    class BidStatus {
        <<enumeration>>
        VALID
        OUTBID
        REJECTED
    }

    class AuctionObserver {
        <<interface>>
        +onBidPlaced(Auction, BidTransaction) void
        +onAuctionExtended(Auction, LocalDateTime) void
        +onAuctionClosed(Auction) void
    }

    class Snapshot {
        <<record>>
        +BigDecimal currentPrice
        +String currentWinnerId
        +int totalBids
        +LocalDateTime endTime
        +BigDecimal minNextBid
    }

    class ItemFactory {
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
        +LIFECYCLE_TICK_SECONDS int
        +DB_HOST / DB_PORT / DB_NAME
        +DB_USER / DB_PASSWORD
    }

    Entity <|-- User
    Entity <|-- Item
    Entity <|-- Auction
    Entity <|-- BidTransaction
    Entity <|-- AutoBid
    User --> Role
    User --> UserStatus
    Item <|-- Electronics
    Item <|-- Art
    Item <|-- Vehicle
    Item <|-- Fashion
    Item <|-- Collectible
    Item <|-- OtherItem
    Item --> ItemCategory
    Item --> ItemCondition
    ItemFactory ..> Item : creates
    User ..> PasswordEncoder : hashes
    Auction "1" --> "1" Item : itemId
    Auction --> AuctionStatus
    Auction ..> Snapshot : getSnapshot()
    Auction "1" *-- "*" BidTransaction : auctionId
    BidTransaction --> BidStatus
    Auction "1" *-- "*" AutoBid : auctionId
    AuctionObserver ..> Auction : observes
```

### Cây kế thừa Ngoại lệ nghiệp vụ (`model/exception`)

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

## 2. Tổng quan luồng dữ liệu khởi tạo & bảo toàn bất biến (Data Flow)

```mermaid
flowchart LR
    SQL["schema.sql + docker-compose.yml"] -->|"0. Khởi tạo bảng MySQL"| DB[("MySQL Database")]
    DS["DataSeeder (bootstrap)"] -->|"1. Nạp tài khoản mẫu"| PE["PasswordEncoder (SHA-256 + Salt)"]
    PE -->|"2. Trả hash & salt"| US["User Entity (Role / UserStatus)"]
    DS -->|"3. Tạo sản phẩm mẫu"| IF["ItemFactory (createItem)"]
    IF -->|"4. Khởi tạo subclass theo ItemCategory"| IT["Electronics / Art / Vehicle / Fashion / Collectible / OtherItem"]
    DS -->|"5. Mở phiên đấu giá"| AU["Auction Entity (ReentrantLock)"]
    DS -->|"6. Seed idempotent qua Service/JDBC"| DB
    AC["AppConfig (.env)"] -.->|"7. Cung cấp cấu hình DB & Anti-Sniping"| AU
    AU -->|"8. Phát sự kiện qua Interface"| AO["AuctionObserver"]
```

---

## 3. Tuần tự thực hiện 1 nhiệm vụ – Khởi tạo Item & Đặt giá an toàn trên Entity

```mermaid
sequenceDiagram
    participant Service as "ItemManager / BidManager"
    participant Factory as "ItemFactory"
    participant User as "User Entity"
    participant Auction as "Auction Entity"
    participant Config as "AppConfig"

    Service->>Factory: "1. createItem(category, name, sellerId, price, condition, attrs)"
    Factory->>Factory: "2. Kiểm tra attrs theo SUPPORTED_ATTRIBUTE_KEYS"
    Factory-->>Service: "3. Trả về Electronics / Art / Vehicle / Fashion / Collectible / OtherItem"

    Service->>User: "4. tryReserve(reserveAmount) [synchronized]"
    User-->>Service: "5. true (đã trừ tạm giữ balance)"

    Service->>Auction: "6. placeBid(bidderId, amount) [ReentrantLock]"
    Auction->>Auction: "7. Kiểm tra RUNNING, endTime, sellerId, minNextBid"
    Auction-->>Service: "8. Cập nhật currentPrice, currentWinnerId, trả BidTransaction"

    Service->>Config: "9. Đọc SNIPING_THRESHOLD_SECONDS"
    Service->>Auction: "10. extend(SNIPING_EXTENSION_SECONDS) nếu sát giờ"
```
