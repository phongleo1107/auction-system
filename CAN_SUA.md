# CAN_SUA – Danh Sách Lỗi Cần Vá & Phân Công Trách Nhiệm

Tài liệu tổng hợp các lỗi còn tồn đọng (bao gồm các đầu việc giao thêm, lỗi hiệu năng Auto-Bid đa luồng và các lỗi nghiêm trọng qua rà soát mã nguồn), phân công theo đúng phạm vi package của từng thành viên như trong `TIEN_DO.md`.

---

## 1. Nguyễn Văn Toàn – Model, Cấu hình, Bảo mật & DataSeeder

### Lỗi / Đầu việc cần vá

- [ ] **[P1 - Cao] [Model / SQL] Bổ sung các loại sản phẩm & SQL Schema (`ItemCategory`, `ItemFactory`, `schema.sql`):**
  - Bổ sung đầy đủ các loại sản phẩm (`FASHION`, `COLLECTIBLE`) vào `ItemCategory` & `ItemFactory` và trường thuộc tính tương ứng theo giao diện đấu giá.
  - Tạo `src/main/resources/sql/schema.sql`, `docker-compose.yml`, `.env.example` cho MySQL (`items` gồm cột chung + `attributes` `JSON` + `image_url`, `auto_bids` có `step`).
- [ ] **[P1 - Cao] [Hợp đồng Model] Hỗ trợ trường ảnh & bước nhảy Auto-Bid (`Item`, `AutoBid`, `DataSeeder`):**
  - Bổ sung `imageUrl` trên `Item`, `step` trên `AutoBid` và cập nhật `DataSeeder` seed idempotent vào MySQL.

---

## 2. Lê Hải Phong – Tầng JDBC DAO (MySQL), Nghiệp vụ, Tài liệu & Kiểm thử

### Lỗi / Đầu việc cần vá

- [ ] **[P0 - Nghiêm trọng] [Lưu trữ MySQL] Chuyển tầng lưu trữ sang MySQL qua JDBC (`persistence/db/`, `Jdbc*Dao`, `Service`):**
  - Thêm `mysql-connector-j` vào `pom.xml`, xây dựng `DatabaseConnection` (an toàn đa luồng, không dùng chung 1 `Connection` static) và 5 lớp `Jdbc*Dao`.
  - Gọi `save/update` xuống MySQL sau mọi thao tác mutate Entity (`tryReserve`, `release`, `placeBid`, `OUTBID`, `addRevenue`, `payAuction`, `forfeitAuction`), bọc Transaction khi đặt giá.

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

- [ ] **[P1 - Cao] [Đồng thời / Mạng] `ClientHandler.out` thiếu từ khóa `volatile` (`ClientHandler.java`):**
  - Dòng 29 hiện khai báo `private PrintWriter out;` (thiếu `volatile` dù Javadoc và mô tả trước đó ghi đã thêm), trong khi `close()` gán `this.out = null` không đồng bộ với `synchronized send(...)`.
  - **Hướng vá:** Thêm `volatile` cho `out` (hoặc đồng bộ hóa truy cập `out` giữa `send()` và `close()`).
- [ ] **[P1 - Cao] [Protocol / Routing] Bổ sung route & `ActionType` cho thanh toán / bỏ nhận hàng và chống nghẽn broadcast:**
  - Thêm `ActionType` và đăng ký route `AuthLevel.USER` trong `RequestRouter` cho thao tác thanh toán thắng phiên / từ bỏ nhận hàng (phối hợp Phong & Tú).
  - Phối hợp kiểm soát luồng đẩy `BID_PLACED` trong `AuctionEventManager` khi Auto-Bid phát sinh nhiều sự kiện liên tiếp.

---

## 4. Nguyễn Đình Tú – Giao diện (FXML + CSS), Client JavaFX & Networking

### Lỗi / Đầu việc cần vá

- [ ] **[P0 - Nghiêm trọng] [Hiệu năng UI] Đơ/treo JavaFX Application Thread khi nhận nhiều push `BID_PLACED` (`BiddingController.java`):**
  - `onBidPlacedPush()` gọi `refreshChartAndHistoryViews()` $\rightarrow$ `rebuildChartFromBids()` ở **mỗi một** sự kiện `BID_PLACED`. Hàm này xóa toàn bộ `priceSeries.getData()` và vẽ lại tất cả `1..k` điểm + cài `Tooltip` cho từng điểm + `bidHistoryTable.setItems(...)` trên JavaFX thread. Với 900 lượt bid liên tiếp, UI thread bị quá tải ($\sim 405.000$ node) và treo cứng.
  - **Hướng vá:** Chỉ append điểm mới (hoặc throttle/debounce việc vẽ lại `AreaChart` và cập nhật `TableView`), tuyệt đối không `clear()` và dựng lại toàn bộ biểu đồ cho từng gói push đơn lẻ.
- [ ] **[P0 - Nghiêm trọng] [Nghiệp vụ] `handlePayWinner()` & `handleForfeitWinner()` chỉ đổi trạng thái giả lập ở Client (`BiddingController.java`):**
  - Hai hàm hiện chỉ gán biến cục bộ `currentStatus = "PAID"` hoặc `"CANCELED"` trên UI mà không gửi request lên Server, cũng không trừ tiền phạt thật.
  - **Hướng vá:** Gửi request thanh toán / từ bỏ nhận hàng thật lên Server, cập nhật lại `ClientModel` (số dư, trạng thái phiên) theo `Response`.
- [ ] **[P1 - Cao] [Đồng bộ ảnh] Lỗi ảnh `Item` không được cập nhật trên máy bidder (`ClientModel.java`, `SellerDashboardController.java`):**
  - Hiện tại ảnh sản phẩm khi tạo chỉ lưu trong `ClientModel.localItemImages` trên máy của người bán, nên các máy bidder khác không nhận được ảnh.
  - **Hướng vá:** Gửi dữ liệu/URL ảnh lên Server trong `CREATE_ITEM` và đọc lại trường ảnh từ response `LIST_AUCTIONS` / `GET_AUCTION` thay vì phụ thuộc cache cục bộ `localItemImages`.
- [ ] **[P1 - Cao] [Hợp đồng & Tính năng] Sửa cấu trúc đặt giá/tạo Item khớp `attributes` của Toàn & bổ sung lên lịch tạo phiên (`SellerDashboardController.java`):**
  - Cập nhật form tạo `Item` và cấu trúc đặt giá sao cho khớp với toàn bộ `attributes` theo từng loại sản phẩm mà Toàn liệt kê.
  - Bổ sung phần chọn lịch tạo phiên (`startTime`, `endTime` / thời điểm bắt đầu) trong form `Tạo phiên đấu giá` thay vì chỉ tạo phiên chạy lập tức với `durationMinutes`.
