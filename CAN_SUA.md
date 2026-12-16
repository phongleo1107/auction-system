# CAN_SUA – Danh Sách Lỗi Cần Vá & Phân Công Trách Nhiệm

Tài liệu tổng hợp các lỗi còn tồn đọng (bao gồm các đầu việc giao thêm, lỗi hiệu năng Auto-Bid đa luồng và các lỗi nghiêm trọng qua rà soát mã nguồn), phân công theo đúng phạm vi package của từng thành viên như trong `TIEN_DO.md`.

---

## 1. Nguyễn Văn Toàn – Model, Cấu hình, Bảo mật & DataSeeder

### Lỗi / Đầu việc cần vá

- [x] **[P1 - Cao] [Model / SQL] Bổ sung các loại sản phẩm & SQL Schema (`ItemCategory`, `ItemFactory`, `schema.sql`):**
  - Đã bổ sung đầy đủ `FASHION` (`Fashion`: `brand`, `size`, `material`) và `COLLECTIBLE` (`Collectible`: `origin`, `year`, `rarity`) vào `ItemCategory` & `ItemFactory` kèm hằng số khóa `ATTR_*` và hợp đồng `getSupportedAttributeKeys()`.
  - Đã tạo `src/main/resources/sql/schema.sql`, `docker-compose.yml`, `.env.example` cho MySQL 8.x (`items` gồm cột chung + `attributes` `JSON` + `attributes_json` `JSON` + `image_url`, `auto_bids` có `step` `DECIMAL(18,2)`).
- [x] **[P1 - Cao] [Hợp đồng Model] Hỗ trợ trường ảnh & bước nhảy Auto-Bid (`Item`, `AutoBid`, `DataSeeder`):**
  - Đã bổ sung `imageUrl` trên `Item` (kèm overload `ItemFactory.createItem(..., imageUrl)`), bổ sung `step` + `AutoBid.rehydrate(...)` trên `AutoBid` và cập nhật `DataSeeder` tự đảm bảo schema bảng + seed idempotent an toàn trong Transaction MySQL.

---

## 2. Lê Hải Phong – Tầng JDBC DAO (MySQL), Nghiệp vụ, Tài liệu & Kiểm thử

### Lỗi / Đầu việc cần vá

- [x] **[P0 - Nghiêm trọng] [Lưu trữ MySQL] Chuyển tầng lưu trữ sang MySQL qua JDBC (`persistence/db/`, `Jdbc*Dao`, `Service`):**
  - Đã thêm `mysql-connector-j` vào `pom.xml`, xây dựng `DatabaseConnection` (an toàn đa luồng, `ThreadLocal<Connection>` cho Transaction) và 5 lớp `Jdbc*Dao` (bao gồm `image_url`, thuộc tính `Fashion`/`Collectible` trong `JdbcItemDao` và `step` trong `JdbcAutoBidDao`).
  - Đã gọi `save/update` xuống MySQL sau mọi thao tác mutate Entity (`tryReserve`, `release`, `placeBid`, `OUTBID`, `addRevenue`, `payAuction`, `forfeitAuction`) và bọc Transaction khi đặt giá/thanh toán.

- [x] **[P0 - Nghiêm trọng] [Hiệu năng / Đa luồng] Lag/đơ hệ thống khi Auto-Bid 900 bước nhảy (`BidManager`, `InMemoryBidTransactionDao`):**
  - Đã thay `CopyOnWriteArrayList` + sort mỗi lần đọc trong `InMemoryBidTransactionDao` bằng danh sách đồng bộ riêng theo từng phiên (ghi $O(1)$, `findLatestByAuctionId` $O(1)$, chỉ sort khi mốc thời gian lệch thứ tự).
  - Đã đổi `BidManager.markPreviousBidOutbid` sang cập nhật trực tiếp bid dẫn đầu gần nhất trong $O(1)$ và đưa `notifyBidPlaced`/`notifyAuctionExtended` ra ngoài `synchronized (bidLock)`.
  - Đã hỗ trợ `step` tùy chọn trong `BidManager.setAutoBid`/`BidController.setAutoBid` và tính trực tiếp điểm kết thúc cạnh tranh Auto-Bid (`resolveAutoBidDuel`) để rút gọn 900 bước nhảy xuống tối đa 2 lượt bid/broadcast; đã bổ sung unit test trong `BidManagerTest`.
- [x] **[P0 - Nghiêm trọng] [Bảo mật] Lỗ hổng tự cấp tiền vô hạn khi `REGISTER` (`UserController.java`):**
  - Đã khôi phục kiểm tra `initialBalance <= 100000` (`MAX_INITIAL_BALANCE`) trong `UserController.register`, giữ nguyên test xác minh trong `ServerControllerTest`.
- [x] **[P0 - Nghiêm trọng] [Nghiệp vụ] Thanh toán thắng phiên (`PAID`) & Bỏ nhận hàng (`CANCELED` + phạt 40%) chưa có ở Server; Cộng doanh thu sai thời điểm (`AuctionManager.java`):**
  - Đã bỏ `creditSellerRevenue` khỏi `AuctionManager.closeAuction` và `tickLifecycle` khi phiên vừa chuyển `FINISHED`.
  - Đã bổ sung `AuctionManager.payAuction` (`FINISHED -> PAID` + cộng doanh thu người bán) và `AuctionManager.forfeitAuction` (`FINISHED -> CANCELED` + phạt 40% giá khởi điểm cộng người bán + hoàn phần dư cho người thắng), cùng endpoint `AuctionController.payAuction` (`PAY_AUCTION`) và `forfeitAuction` (`FORFEIT_AUCTION`). Đã cập nhật `docs/api-design.md`, `AuctionManagerTest`, `AuctionLifecycleIntegrationTest` và `ServerControllerTest` (chờ Vũ Hoàng Anh đăng ký `ActionType` + route `RequestRouter`).
- [x] **[P1 - Cao] [Hợp đồng / Đồng thời] `ControllerHelper.toAuctionMap` & `toItemMap` thiếu thuộc tính con của `Item` và chưa dùng `Auction.getSnapshot()`:**
  - `ControllerHelper.toAuctionMap` đã dùng `auction.getSnapshot()` cho `currentPrice`, `currentWinnerId`, `totalBids`, `endTime`, `minNextBid` và tính `remainingSeconds` nhất quán.
  - `ControllerHelper.toItemMap` và `toAuctionMap` đã trả đầy đủ `attributes` của `Electronics`, `Art`, `Vehicle` và `imageUrl` (lưu tại `ItemManager` khi `CREATE_ITEM` truyền `imageUrl`/`imagePath`); đã bổ sung test trong `ServerControllerTest`.

---

## 3. Vũ Hoàng Anh – Network Protocol, Server Routing & Broadcast Realtime

### Lỗi / Đầu việc cần vá

- [x] **[P1 - Cao] [Đồng thời / Mạng] `ClientHandler.out` thiếu từ khóa `volatile` (`ClientHandler.java`):**
  - Dòng 29 hiện khai báo `private PrintWriter out;` (thiếu `volatile` dù Javadoc và mô tả trước đó ghi đã thêm), trong khi `close()` gán `this.out = null` không đồng bộ với `synchronized send(...)`.
  - **Hướng vá:** Thêm `volatile` cho `out` (hoặc đồng bộ hóa truy cập `out` giữa `send()` và `close()`).
- [x] **[P1 - Cao] [Protocol / Routing] Bổ sung route & `ActionType` cho thanh toán / bỏ nhận hàng và chống nghẽn broadcast:**
  - Thêm `ActionType` và đăng ký route `AuthLevel.USER` trong `RequestRouter` cho thao tác thanh toán thắng phiên / từ bỏ nhận hàng (phối hợp Phong & Tú).
  - Phối hợp kiểm soát luồng đẩy `BID_PLACED` trong `AuctionEventManager` khi Auto-Bid phát sinh nhiều sự kiện liên tiếp.

---

## 4. Nguyễn Đình Tú – Giao diện (FXML + CSS), Client JavaFX & Networking

### Lỗi / Đầu việc cần vá

- [x] **[P0 - Nghiêm trọng] [Hiệu năng UI] Đơ/treo JavaFX Application Thread khi nhận nhiều push `BID_PLACED` (`BiddingController.java`):**
  - Đã chuyển `onBidPlacedPush()` sang hàng đợi `ConcurrentLinkedQueue` + cờ `AtomicBoolean` để gom lô (batching) vào duy nhất 1 `Platform.runLater(...)` và chỉ nối tăng dần điểm mới ($O(1)$) lên `AreaChart` và `bidHistoryItems`, không còn `clear()` vẽ lại cả biểu đồ ở từng gói push.
- [x] **[P0 - Nghiêm trọng] [Nghiệp vụ] `handlePayWinner()` & `handleForfeitWinner()` chỉ đổi trạng thái giả lập ở Client (`BiddingController.java`):**
  - Đã kết nối thật `PAY_AUCTION` và `FORFEIT_AUCTION` qua `ClientModel.sendAndWait(...)` trên luồng nền, cập nhật số dư `ClientModel`, phí phạt `penalty` và trạng thái `PAID`/`CANCELED` theo phản hồi từ Server.
- [x] **[P1 - Cao] [Đồng bộ ảnh] Lỗi ảnh `Item` không được cập nhật trên máy bidder (`ClientModel.java`, `SellerDashboardController.java`):**
  - Đã tạo `ProductImageCodec` nén ảnh Seller chọn thành Base64 JPEG Data URI (< 42 KB) gửi trong trường `imageUrl` của `CREATE_ITEM`; mọi máy Bidder giải mã trực tiếp từ `imageUrl` trả về bởi `LIST_AUCTIONS`/`GET_AUCTION`.
- [x] **[P1 - Cao] [Hợp đồng & Tính năng] Sửa cấu trúc đặt giá/tạo Item khớp `attributes` của Toàn & bổ sung lên lịch tạo phiên (`SellerDashboardController.java`):**
  - Đã cập nhật `seller_dashboard.fxml` + `SellerDashboardController` hiển thị động đầy đủ `attributes` của `ELECTRONICS`, `ART`, `VEHICLE`, `OTHER` khớp `ItemFactory`, hiển thị `attributes` trong `BiddingController` và bổ sung `DatePicker` + giờ `HH:mm` lên lịch tạo phiên (`startTime`, `endTime`).
