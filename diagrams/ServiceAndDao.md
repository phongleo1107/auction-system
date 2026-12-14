# Sơ đồ Phần Phụ Trách – Lê Hải Phong
*(Phạm vi: `controller/`, `service/`, `persistence/dao/`)*

---

## 1. Cấu trúc tổng quan phần đảm trách

```mermaid
flowchart TB
    subgraph Network["Tầng Mạng"]
        R["RequestRouter"]
    end

    subgraph Adapter["Tầng Adapter (/controller)"]
        UC["UserController"]
        AC["AuctionController"]
        BC["BidController"]
        ADC["AdminController"]
        CH["ControllerHelper (DTO)"]
    end

    subgraph Service["Tầng Nghiệp vụ (/service)"]
        UM["UserManager"]
        IM["ItemManager"]
        AM["AuctionManager"]
        BM["BidManager"]
    end

    subgraph Persistence["Tầng Lưu trữ RAM (/persistence/dao)"]
        UD["InMemoryUserDao"]
        ID["InMemoryItemDao"]
        AD["InMemoryAuctionDao"]
        BD["InMemoryBidTransactionDao"]
        ABD["InMemoryAutoBidDao"]
    end

    R --> UC & AC & BC & ADC
    UC & AC & BC & ADC -.-> CH
    UC --> UM
    AC --> IM & AM
    BC --> BM & AM & UM
    ADC --> UM & AM
    UM --> UD
    IM --> ID
    AM --> AD
    BM --> BD & ABD
```

---

## 2. Tổng quan luồng dữ liệu có thứ tự các bước

```mermaid
flowchart LR
    UT["Unit Test (BidManagerTest)"] -->|"Test trực tiếp đa luồng"| SV["Service Managers (User/Item/Auction/Bid)"]
    RR["RequestRouter (Tầng mạng)"] -->|"1. Request + Session"| CT["Adapter Controllers (User/Auction/Bid/Admin)"]
    CT -->|"2. Tham số Java thuần"| SV
    SV -->|"3. Đọc/Ghi Entity"| DAO["InMemory*Dao (JVM Heap)"]
    DAO -->|"4. Trả Entity (User/Auction/Bid)"| SV
    SV -->|"5. Cập nhật an toàn luồng"| MD["Model Entities (tryReserve / placeBid / release)"]
    SV -.->|"6. Phát sự kiện"| OB["AuctionObserver (Real / Mockito)"]
    SV -->|"7. Entity hoặc Exception"| CT
    CT -->|"8. Response (DTO/Error)"| RR
```

---

## 3. Tuần tự thực hiện 1 nhiệm vụ – Đặt giá (`placeBid` + `processAutoBids`)

```mermaid
sequenceDiagram
    participant RR as "RequestRouter"
    participant BC as "BidController"
    participant BM as "BidManager"
    participant DAO as "InMemory*Dao (JVM Heap)"
    participant Entity as "User / Auction Entity"
    participant Obs as "AuctionObserver"

    RR->>BC: "placeBid(Request, Session)"
    BC->>BC: "Lấy userId từ Session, parse auctionId & amount"
    BC->>BM: "placeBid(auctionId, bidderId, amount)"
    BM->>DAO: "Tìm Auction & User trong RAM"
    DAO-->>BM: "Trả về Auction, User"
    BM->>Entity: "user.tryReserve(reserveAmount)"
    BM->>Entity: "auction.placeBid(bidderId, amount)"
    BM->>Entity: "Hoàn tiền người bị vượt giá (release)"
    BM->>DAO: "Đánh dấu bid cũ OUTBID (O(1)) & lưu BidTransaction mới"
    BM-->>Obs: "onBidPlaced(auction, bid) [ngoài khóa]"
    BM->>BM: "processAutoBids(auctionId) - tính chốt cạnh tranh"
    BM-->>BC: "Trả về BidTransaction (hoặc ném Exception)"
    BC->>BC: "Đóng gói DTO qua ControllerHelper.toBidMap"
    BC-->>RR: "Response.success / Response.error"
```
