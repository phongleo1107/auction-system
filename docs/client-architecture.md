# Kiến Trúc & Chi Tiết Phần Client JavaFX (Nguyễn Đình Tú)

Tài liệu mô tả chi tiết kiến trúc, sơ đồ luồng điều hướng, cơ chế cập nhật realtime, đồng bộ ảnh sản phẩm qua mạng và bộ kiểm thử của tầng **Client JavaFX** trong hệ thống Đấu giá Trực tuyến.

---

## 1. Phạm Vi Phụ Trách

| Nhóm tệp | Đường dẫn | Vai trò |
|---|---|---|
| Khởi chạy & Điều phối | `client/ClientApp.java`, `client/Launcher.java` | Quản lý `Stage` chính, nạp CSS dùng chung, chuyển cảnh `switchScene(...)` an toàn trên JavaFX Application Thread |
| Trạng thái & Kết nối | `client/model/ClientModel.java`, `client/network/ServerConnection.java` | Lưu session, cache phiên, ghép cặp `Request ↔ Response` theo `requestId`, xử lý `PUSH` realtime & `FORCE_LOGOUT` |
| 7 Controller | `client/controller/*Controller.java` | Xử lý tương tác UI, validate đầu vào, gọi mạng bất đồng bộ trên luồng nền và cập nhật giao diện qua `Platform.runLater(...)` |
| Tiện ích UI | `client/util/MoneyInputFormatter.java`, `PasswordToggle.java`, `AuctionCardFactory.java`, `ProductImageCodec.java` | Định dạng tiền VNĐ có dấu phẩy, ẩn/hiện mật khẩu, dựng thẻ/ảnh sản phẩm, mã hóa ảnh Base64 gọn nhẹ |
| Giao diện & Tài nguyên | `resources/fxml/*.fxml`, `resources/css/style.css`, `resources/images/*.png` | 7 màn hình FXML, bảng màu CSS thống nhất, logo UET và ảnh sản phẩm chuẩn 2× HiDPI |
| Kiểm thử Client | `src/test/java/com/team/auction/client/ClientValidationAndFormatTest.java` | Unit test headless kiểm chứng validator, format tiền, lọc phiên, nhãn biểu đồ, thuộc tính `Item`, lên lịch, `FORCE_LOGOUT` và mã hóa ảnh |

---

## 2. Sơ Đồ Kiến Trúc 3 Tầng Phía Client

```mermaid
flowchart LR
    subgraph View["Tầng Giao Diện (FXML + CSS)"]
        FXML["7 màn hình FXML\n(login, register, profile,\nauction_list, bidding,\nseller_dashboard, admin_panel)"]
        CSS["style.css + images/*.png"]
    end

    subgraph Ctrl["Tầng Điều Khiển (Controller & Util)"]
        Controllers["7 JavaFX Controllers"]
        Utils["MoneyInputFormatter\nPasswordToggle\nAuctionCardFactory\nProductImageCodec"]
    end

    subgraph StateNet["Tầng Trạng Thái & Mạng"]
        Model["ClientModel (Singleton)\n- Session & Cache\n- pendingRequests (CompletableFuture)\n- pushHandlers (Map)"]
        Conn["ServerConnection\n- 1 Socket TCP NDJSON\n- 1 Reader Thread nền\n- send() đồng bộ hóa"]
    end

    Server["ServerMain / ClientHandler\n(TCP JSON Port 8888)"]

    FXML <--> Controllers
    CSS --> FXML
    Controllers --> Utils
    Controllers -- "Worker Thread\nsendAndWait() / sendRequest()" --> Model
    Model -- "Platform.runLater(...)\nPUSH / FORCE_LOGOUT" --> Controllers
    Model <--> Conn
    Conn <== "NDJSON (1 dòng = 1 gói tin)" ==> Server
```

### Nguyên tắc đa luồng an toàn UI
1. **Không gọi Socket trên JavaFX Application Thread:** Mọi thao tác mạng (`LOGIN`, `LIST_AUCTIONS`, `PLACE_BID`, `CREATE_ITEM`, `CREATE_AUCTION`, ...) đều chạy trong daemon worker thread riêng để giao diện không bao giờ bị treo/đơ.
2. **Luồng đọc duy nhất (`ServerConnection`):** Đọc liên tục từng dòng JSON từ `BufferedReader`, phân loại tự động:
   - `action == FORCE_LOGOUT` → xóa session, lưu thông báo `"Tài khoản đã bị khóa"`, quay về `login.fxml`.
   - `status == PUSH` → chuyển tới `pushHandlers` (`BID_PLACED`, `AUCTION_EXTENDED`, `AUCTION_CLOSED`).
   - Có `requestId` khớp → hoàn thành `CompletableFuture<Response>` tương ứng.
3. **Cập nhật giao diện an toàn:** Mọi thao tác thay đổi Node JavaFX (`Label`, `TableView`, `AreaChart`, `switchScene`) từ luồng nền đều bọc trong `Platform.runLater(...)`.

---

## 3. Sơ Đồ Luồng Điều Hướng 7 Màn Hình

```mermaid
flowchart TD
    Login["login.fxml\nĐăng nhập (Logo UET)"]
    Register["register.fxml\nĐăng ký tài khoản"]
    Home["auction_list.fxml\nTrang chủ Master-Detail 2 cột"]
    Profile["profile.fxml\nHồ sơ cá nhân, Nạp tiền, Đổi MK"]
    Seller["seller_dashboard.fxml\nThêm SP theo ItemFactory & Lên lịch phiên"]
    Bidding["bidding.fxml\nPhòng đấu giá, AreaChart & Auto-Bid"]
    Admin["admin_panel.fxml\nQuản trị User & Phiên (chỉ ADMIN)"]

    Login -- "Đăng ký ngay" --> Register
    Register -- "Quay lại / Thành công" --> Login
    Login -- "LOGIN thành công" --> Home

    Home -- "Tài khoản" --> Profile
    Home -- "+ Tạo phiên" --> Seller
    Home -- "Đặt giá / Double-click" --> Bidding
    Home -- "Quản trị (Role == ADMIN)" --> Admin
    Home -- "Đăng xuất" --> Login

    Profile -- "Quay lại" --> Home
    Seller -- "Quay lại" --> Home
    Bidding -- "Quay lại (UNWATCH_AUCTION)" --> Home
    Admin -- "Quay lại" --> Home

    Home -. "PUSH FORCE_LOGOUT" .-> Login
    Bidding -. "PUSH FORCE_LOGOUT" .-> Login
    Seller -. "PUSH FORCE_LOGOUT" .-> Login
```

---

## 4. Sơ Đồ Tuần Tự: Đấu Giá Realtime & Đồng Bộ Ảnh Sản Phẩm

```mermaid
sequenceDiagram
    actor Seller as Seller (Client A)
    participant Server as Server (Router + EventManager)
    actor Bidder as Bidder (Client B)

    Seller->>Seller: Chọn ảnh SP -> ProductImageCodec nén JPEG Base64 (< 42KB)
    Seller->>Server: CREATE_ITEM (attributes theo ItemCategory + ảnh nhúng trong description)
    Server-->>Seller: OK (itemId)
    Seller->>Server: CREATE_AUCTION (itemId, minBidStep, startTime lên lịch, durationMinutes)
    Server-->>Seller: OK (Auction PENDING / RUNNING)

    Bidder->>Server: LIST_AUCTIONS
    Server-->>Bidder: Danh sách phiên (kèm itemDescription chứa ảnh Base64)
    Bidder->>Bidder: ProductImageCodec giải mã Base64 -> hiển thị ảnh SP sắc nét

    Bidder->>Server: WATCH_AUCTION + GET_AUCTION + BID_HISTORY
    Server-->>Bidder: Chi tiết phiên + Lịch sử bid (AreaChart + TableView 4 cột)

    Bidder->>Server: PLACE_BID (hoặc SET_AUTO_BID)
    Server-->>Bidder: OK (Đặt giá thành công)
    Server--)Seller: PUSH BID_PLACED (currentPrice, bidderName, bidTime, totalBids)
    Server--)Bidder: PUSH BID_PLACED (currentPrice, bidderName, bidTime, totalBids)
    Note over Seller,Bidder: Platform.runLater(): cập nhật giá, xóa lỗi cũ, vẽ điểm mới trên AreaChart & TableView
```

---

## 5. Chi Tiết Các Màn Hình & Hợp Đồng Dữ Liệu

### 5.1. Hợp đồng `attributes` khi tạo sản phẩm (`SellerDashboardController` ↔ `ItemFactory`)
Khi người bán đổi danh mục ở `categoryComboBox`, giao diện tự động hiển thị đúng các trường thuộc tính tương ứng:

| `ItemCategory` | Các trường nhập trên UI | Khóa gửi trong `attributes` | Kiểu dữ liệu |
|---|---|---|---|
| `ELECTRONICS` | Thương hiệu, Mẫu mã/Dòng SP, Bảo hành (tháng) | `brand`, `model`, `warrantyMonths` | String, String, int $\ge 0$ |
| `ART` | Tác giả/Nghệ sĩ, Năm sáng tác, Chất liệu | `artist`, `yearCreated`, `medium` | String, int $\ge 0$, String |
| `VEHICLE` | Hãng xe, Dòng xe, Năm sản xuất, Số km đã đi | `make`, `model`, `year`, `mileageKm` | String, String, int $\ge 0$, int $\ge 0$ |
| `OTHER` | Không yêu cầu thuộc tính riêng | `{}` | — |

### 5.2. Lên lịch tạo phiên đấu giá (`CREATE_AUCTION`)
- **Mở ngay (mặc định):** Gửi `itemId`, `durationMinutes`, `minBidStep` → Server tạo phiên ở trạng thái `RUNNING`.
- **Lên lịch bắt đầu sau:** Tích chọn `Lên lịch bắt đầu sau`, chọn ngày (`DatePicker`) và giờ (`HH:mm`), Client kiểm tra thời điểm phải ở tương lai rồi gửi thêm `startTime` và `endTime` (ISO-8601) → Server tạo phiên ở trạng thái `PENDING` và bộ lập lịch tự mở phiên khi đến giờ.

### 5.3. Biểu đồ giá (`AreaChart`) & Bảng Lịch sử đặt giá (`BiddingController`)
- **Biểu đồ `AreaChart`:** Đường xanh dương + vùng đổ màu gradient mềm, trục Y rút gọn đơn vị `tr`, bộ lọc khung thời gian (`Tất cả | 1 giờ | Hôm nay`), nhãn trục X duy nhất (`#index\nHH:mm:ss`) tránh dồn cột khi nhiều lượt Auto-Bid diễn ra trong cùng 1 giây, kèm `Tooltip` khi di chuột qua từng điểm.
- **Bảng Lịch sử đặt giá:** `TableView` 4 cột (`Người đặt | Số tiền | Thời gian | Trạng thái`) với pill xanh `Dẫn đầu` cho lượt cao nhất và `Bị vượt` cho các lượt trước đó.

### 5.4. Đồng bộ ảnh sản phẩm qua mạng (`ProductImageCodec`)
- Ảnh người bán chọn từ máy tính được thu nhỏ tối đa `360×240` bằng nội suy `Bicubic` và nén JPEG thích ứng sang `data:image/jpeg;base64,...` dưới ngưỡng `42 KB` (an toàn trong giới hạn `65.536 byte` của `ClientHandler.MAX_LINE_LENGTH`).
- Nhúng gọn vào cuối `description` bằng thẻ `[[IMG_DATA:...]]` và tự động bóc tách khi hiển thị ở mọi máy Bidder/Admin (`ProductImageCodec.stripImageMarker` đảm bảo nhãn mô tả luôn sạch sẽ).

---

## 6. Kiểm Thử Tự Động Phía Client

Tệp kiểm thử headless: `src/test/java/com/team/auction/client/ClientValidationAndFormatTest.java` bao phủ:
1. Định dạng & parse tiền VNĐ có dấu phẩy (`MoneyInputFormatter`).
2. Validate Đăng ký & Hồ sơ (`RegisterController`, `ProfileController`).
3. Bộ lọc trạng thái, danh mục và tìm kiếm phiên (`AuctionListController`).
4. Validate đặt giá thủ công, Auto-Bid, đếm ngược, phí phạt 40% và nhãn biểu đồ duy nhất (`BiddingController`).
5. Validate tạo sản phẩm, đóng gói `attributes` theo `ItemFactory` (`ELECTRONICS`, `ART`, `VEHICLE`), kiểm tra lên lịch tương lai (`SellerDashboardController`) và tìm kiếm Admin (`AdminPanelController`).
6. Quản lý session, `FORCE_LOGOUT` và giải mã/nhúng ảnh Base64 qua `ProductImageCodec` + `AuctionCardFactory`.
