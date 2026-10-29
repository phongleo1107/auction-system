# PRD – Yêu cầu & Thiết kế Hệ thống Đấu giá

---

## 1. Yêu cầu Chức năng Cốt lõi
* **F1. Quản lý Người dùng:** Đăng ký, đăng nhập. Phân quyền: `Bidder` (đặt giá), `Seller` (đăng hàng), `Admin` (quản trị).
* **F2. Quản lý Sản phẩm:** Thêm/sửa/xóa sản phẩm thuộc 3 loại: `Electronics`, `Art`, `Vehicle`.
* **F3. Đặt giá Realtime:** Đặt giá hợp lệ (giá đặt > giá hiện tại), cập nhật người dẫn đầu ngay lập tức.
* **F4. Vòng đời Phiên đấu giá:** Tự động chuyển trạng thái: `OPEN` ➔ `RUNNING` ➔ `FINISHED` ➔ `PAID`/`CANCELED`.
* **F5. Xử lý Ngoại lệ Custom:**
  * `InvalidBidException`: Đặt giá không hợp lệ.
  * `AuctionClosedException`: Đặt giá khi phiên đã đóng.
  * `AuthenticationException`: Lỗi đăng nhập hoặc sai quyền.
* **F6. Đồng thời & An toàn dữ liệu:** Xử lý đa luồng trên Server, chống lost update, dùng `synchronized`.

---

## 2. Sơ đồ Lớp Chi tiết (Class Diagram)
```mermaid
classDiagram
    class Entity {
        <<abstract>>
        #String id
        #LocalDateTime createdAt
        +getId() String
    }

    class User {
        <<abstract>>
        #String username
        #String password
        #String fullName
        +getRoleName()* String
    }

    class Bidder {
        +getRoleName() String
    }
    class Seller {
        +getRoleName() String
    }
    class Admin {
        +getRoleName() String
    }

    class Item {
        <<abstract>>
        #String name
        #String description
        #double startingPrice
        +getItemType()* String
    }

    class Electronics {
        -String brand
        -int warrantyMonths
    }
    class Art {
        -String artist
        -int creationYear
    }
    class Vehicle {
        -String brand
        -int manufactureYear
    }

    class AuctionStatus {
        <<enumeration>>
        OPEN
        RUNNING
        FINISHED
        PAID
        CANCELED
    }

    class Auction {
        -String id
        -Item item
        -Seller seller
        -double currentPrice
        -Bidder currentWinner
        -LocalDateTime endTime
        -AuctionStatus status
        -List~BidTransaction~ bidHistory
        +placeBid(Bidder bidder, double amount)
    }

    class BidTransaction {
        -String id
        -String auctionId
        -String bidderId
        -double amount
        -LocalDateTime timestamp
    }

    class AuctionManager {
        <<Singleton>>
        -static AuctionManager instance
        -Map~String, User~ users
        -Map~String, Auction~ auctions
        +getInstance() AuctionManager
        +registerUser(User user)
        +createAuction(Auction auction)
        +placeBid(String auctionId, String bidderId, double amount)
    }

    Entity <|-- User
    Entity <|-- Item
    User <|-- Bidder
    User <|-- Seller
    User <|-- Admin
    Item <|-- Electronics
    Item <|-- Art
    Item <|-- Vehicle
    Auction "1" *-- "1" Item
    Auction "1" *-- "1" Seller
    Auction "1" *-- "0..1" Bidder
    Auction "1" *-- "*" BidTransaction
    Auction --> AuctionStatus
    AuctionManager "1" o-- "*" Auction
    AuctionManager "1" o-- "*" User
```

---

## 3. Mẫu Thiết kế (Design Patterns)
* **Singleton Pattern:** Áp dụng tại `AuctionManager` để đảm bảo duy nhất một đối tượng quản lý bộ nhớ Server.
* **Factory Method:** Áp dụng tại `ItemFactory` để khởi tạo các đối tượng `Electronics`, `Art`, `Vehicle`.
* **Observer Pattern:** Dùng để thông báo biến động giá từ Server tới tất cả Client đang xem.
