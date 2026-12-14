# Sơ đồ Phần Phụ Trách – Vũ Hoàng Anh
*(Phạm vi: `protocol/`, `server/`, `server/command/`, `server/observer/`)*

---

## 1. Cấu trúc tổng quan phần đảm trách

```mermaid
flowchart TD
    subgraph Protocol ["Giao thức (/protocol)"]
        AT["ActionType"]
        RQ["Request / Response / ResponseStatus"]
        JH["JsonHelper (Gson NDJSON)"]
    end

    subgraph ServerCore ["Lõi Server TCP (/server)"]
        SM["ServerMain (ThreadPoolExecutor + DB Init + DataSeeder)"]
        CH["ClientHandler (Socket NDJSON + volatile out)"]
        SS["Session (userId, username, role)"]
        RR["RequestRouter (EnumMap + AuthLevel)"]
        CMD["CommandHandler & AuthLevel (PUBLIC/USER/ADMIN)"]
    end

    subgraph Realtime ["Phát sự kiện Realtime (/server/observer)"]
        AEM["AuctionEventManager (AuctionObserver)"]
        MS["MapSubscriptions (auctionId -> Clients)"]
        AC["activeClients (FORCE_LOGOUT)"]
    end

    subgraph Controllers ["Tầng Controller"]
        CT["User / Auction / Bid / AdminController"]
    end

    SM --> CH
    CH --> SS
    CH --> RR
    CH --> JH
    RR --> CMD
    RR --> CT
    RR --> AEM
    AEM --> MS
    AEM --> AC
    AEM --> CH
    RR --> AT
    CH --> RQ
```

---

## 2. Tổng quan luồng dữ liệu xử lý Request & Push Realtime

```mermaid
flowchart LR
    CL["JavaFX Client (TCP Socket)"] -->|"1. Dòng NDJSON Request"| CH["ClientHandler"]
    CH -->|"2. Giải tuần tự Gson"| RR["RequestRouter"]
    RR -->|"3. Kiểm tra Session, AuthLevel & BANNED"| SS["Session / UserManager"]
    RR -->|"4. Điều phối CommandHandler"| CT["Adapter Controllers"]
    CT -->|"5. Trả Response DTO"| RR
    RR -->|"6. Nếu BAN_USER -> forceLogoutUser"| AEM["AuctionEventManager"]
    RR -->|"7. Trả Response trực tiếp"| CH
    SV["AuctionManager / BidManager"] -.->|"8. Gọi Observer (onBidPlaced / Closed)"| AEM
    AEM -.->|"9. Broadcast Response.push theo phiên"| CH
    CH -->|"10. Ghi NDJSON đồng bộ ra Socket"| CL
```

---

## 3. Tuần tự thực hiện 1 nhiệm vụ – Theo dõi phiên & Nhận Push Realtime (`WATCH_AUCTION` + `BID_PLACED`)

```mermaid
sequenceDiagram
    participant Client as "Client Socket"
    participant Handler as "ClientHandler"
    participant Router as "RequestRouter"
    participant AEM as "AuctionEventManager"
    participant Service as "BidManager"

    Client->>Handler: "1. {action: WATCH_AUCTION, data: {auctionId}}"
    Handler->>Router: "2. route(request, clientHandler, eventManager)"
    Router->>AEM: "3. subscribe(auctionId, clientHandler)"
    Router-->>Handler: "4. Response.success(WATCH_AUCTION)"
    Handler-->>Client: "5. Gửi JSON xác nhận theo dõi"

    Note over Service,AEM: "Khi có người khác đặt giá thành công"
    Service->>AEM: "6. onBidPlaced(auction, bidTransaction)"
    AEM->>AEM: "7. Đóng gói Response.push(BID_PLACED, data)"
    AEM->>Handler: "8. broadcast(auctionId) -> send(push)"
    Handler-->>Client: "9. Đẩy JSON BID_PLACED realtime tới Client"
```
