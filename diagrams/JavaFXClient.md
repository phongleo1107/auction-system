# Sơ đồ Phần Phụ Trách – Nguyễn Đình Tú
*(Phạm vi: `client/` [Controller, Model, Network, Util], `resources/` [FXML, CSS])*

---

## 1. Cấu trúc tổng quan phần đảm trách

```mermaid
flowchart TD
    subgraph View ["Giao diện (/resources/fxml & css)"]
        FXML["login, register, auction_list, bidding, profile, seller_dashboard, admin_panel"]
        CSS["style.css"]
    end

    subgraph ClientControllers ["JavaFX Controllers (/client/controller)"]
        LC["LoginController / RegisterController"]
        ALC["AuctionListController"]
        BC["BiddingController (AreaChart + TableView)"]
        SDC["SellerDashboardController"]
        PC["ProfileController"]
        APC["AdminPanelController"]
    end

    subgraph ClientCore ["Trạng thái & Mạng (/client/model & network)"]
        CM["ClientModel (Singleton, pendingRequests, pushHandlers)"]
        SC["ServerConnection (TCP Socket, Reader Thread)"]
        UTIL["AuctionCardFactory / MoneyInputFormatter / PasswordToggle"]
    end

    FXML --> ClientControllers
    CSS --> FXML
    ClientControllers --> UTIL
    ClientControllers --> CM
    CM --> SC
    SC <==>|"NDJSON over TCP"| SRV["ServerMain (Port 8888)"]
```

---

## 2. Tổng quan luồng dữ liệu Client JavaFX (Request – Response & Push)

```mermaid
flowchart LR
    User["Người dùng (JavaFX UI)"] -->|"1. Thao tác trên FXML"| Ctrl["JavaFX Controller"]
    Ctrl -->|"2. Validate đầu vào & tạo luồng nền"| CM["ClientModel"]
    CM -->|"3. Đăng ký CompletableFuture theo requestId"| SC["ServerConnection"]
    SC -->|"4. Gửi Request NDJSON"| Server["Server TCP"]
    Server -->|"5. Trả Response hoặc Push Event"| SC
    SC -->|"6. Reader Thread gọi onIncomingResponse"| CM
    CM -->|"7a. Complete Future (Response trực tiếp)"| Ctrl
    CM -.->|"7b. Gọi pushHandlers (BID_PLACED / FORCE_LOGOUT)"| Ctrl
    Ctrl -->|"8. Platform.runLater cập nhật Label/Chart/Table"| User
```

---

## 3. Tuần tự thực hiện 1 nhiệm vụ – Đặt giá & Cập nhật phòng đấu giá (`BiddingController`)

```mermaid
sequenceDiagram
    participant User as "Bidder (UI)"
    participant BC as "BiddingController"
    participant CM as "ClientModel"
    participant SC as "ServerConnection"
    participant Server as "Server"

    User->>BC: "1. Nhập giá và bấm Đặt giá"
    BC->>BC: "2. validateManualBid(...) trên UI Thread"
    BC->>CM: "3. [Worker Thread] sendAndWait(PLACE_BID, payload)"
    CM->>SC: "4. send(Request + requestId)"
    SC->>Server: "5. Gửi JSON PLACE_BID"
    Server-->>SC: "6. Trả Response.success (requestId)"
    SC-->>CM: "7. onIncomingResponse -> complete Future"
    CM-->>BC: "8. Nhận Response thành công"

    Server-->>SC: "9. Push BID_PLACED tới các Client đang WATCH"
    SC-->>CM: "10. Phân loại PUSH -> gọi pushHandlers"
    CM-->>BC: "11. onBidPlacedPush(Response)"
    BC->>User: "12. Platform.runLater cập nhật giá, bảng lịch sử & AreaChart"
```
