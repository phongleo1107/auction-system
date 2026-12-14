# CAN_SUA – Danh Sách Lỗi Cần Vá & Phân Công Trách Nhiệm

Tài liệu tổng hợp các lỗi còn tồn đọng (bao gồm các đầu việc giao thêm, lỗi hiệu năng Auto-Bid đa luồng và các lỗi nghiêm trọng qua rà soát mã nguồn), phân công theo đúng phạm vi package của từng thành viên như trong `TIEN_DO.md`.

---

## 1. Nguyễn Văn Toàn – Model, Cấu hình, Bảo mật & DataSeeder

### Lỗi / Đầu việc cần vá

- [ ] **[P1 - Cao] [Frontend / Model] Bổ sung các loại sản phẩm trên giao diện đấu giá:**
  - Bổ sung đầy đủ các loại sản phẩm (`ItemCategory`: `ELECTRONICS`, `ART`, `VEHICLE`, `OTHER`) và các trường thuộc tính tương ứng trong giao diện đấu giá theo hợp đồng `ItemFactory` (`brand`, `model`, `warrantyMonths`, `artist`, `yearCreated`, `medium`, `make`, `year`, `mileageKm`).
- [ ] **[P1 - Cao] [Hợp đồng Model] Hỗ trợ trường ảnh & bước nhảy Auto-Bid (phối hợp Phong & Tú):**
  - Bổ sung trường lưu thông tin ảnh trên `Item` (ví dụ `imageUrl` hoặc `imageData`) để đồng bộ qua JSON giữa người bán và máy bidder, thay cho việc lưu cục bộ ở Client.
  - Phối hợp chốt trường `step` trên `AutoBid` nếu Server hỗ trợ bước nhảy tùy chỉnh cho đặt giá tự động.

---

## 2. Lê Hải Phong – Lưu trữ In-Memory, Nghiệp vụ, Tài liệu & Kiểm thử

### Lỗi / Đầu việc cần vá

- [ ] **[P0 - Nghiêm trọng] [Hiệu năng / Đa luồng] Lag/đơ hệ thống khi Auto-Bid 900 bước nhảy (`BidManager`, `InMemoryBidTransactionDao`):**
  - `BidManager.processAutoBids` đang chạy đồng bộ trên luồng `ClientHandler` tối đa `MAX_AUTO_BID_ROUNDS = 1000` vòng, mỗi vòng chỉ tăng đúng 1 `minBidStep` (bỏ qua `step` từ Client) và gọi `notifyBidPlaced(...)` ngay trong `synchronized (bidLock)`, đẩy 900 gói `BID_PLACED` liên tiếp.
  - `BidManager.markPreviousBidsOutbid` gọi `bidDao.findByAuctionId(auctionId)` ở **mỗi lượt bid**, trong khi `InMemoryBidTransactionDao` dùng `CopyOnWriteArrayList` và `stream().sorted(...).toList()` mỗi lần truy vấn $\Rightarrow$ độ phức tạp $O(N^2 \log N)$ khi có 900 lượt bid.
  - **Hướng vá:** Tối ưu cấu trúc lưu trữ lịch sử bid (tránh copy mảng `CopyOnWriteArrayList` và sort lại toàn bộ mỗi lượt bid), chỉ cập nhật trạng thái bid dẫn đầu trước đó thay vì quét toàn bộ danh sách, và tính toán bước nhảy/giải quyết cạnh tranh Auto-Bid hiệu quả hơn (hỗ trợ `step` hoặc tính trực tiếp mức giá thắng) để tránh phát hàng trăm broadcast thừa.
- [ ] **[P0 - Nghiêm trọng] [Bảo mật] Lỗ hổng tự cấp tiền vô hạn khi `REGISTER` (`UserController.java`):**
  - Commit `640325b` đã xóa kiểm tra giới hạn `initialBalance <= 100000` trong `UserController.register`, cho phép người dùng gửi `"balance"` tùy ý khi đăng ký (trái với mô tả Javadoc và `TIEN_DO.md`).
  - **Hướng vá:** Khôi phục kiểm tra giới hạn số dư khởi tạo hợp lệ khi đăng ký công khai.
- [ ] **[P0 - Nghiêm trọng] [Nghiệp vụ] Thanh toán thắng phiên (`PAID`) & Bỏ nhận hàng (`CANCELED` + phạt 40%) chưa có ở Server; Cộng doanh thu sai thời điểm (`AuctionManager.java`):**
  - `AuctionManager.closeAuction` và `tickLifecycle` đang gọi `creditSellerRevenue(sellerId, finalPrice)` ngay khi phiên vừa chuyển `FINISHED`, trước khi người thắng thanh toán hoặc kể cả khi người thắng bỏ nhận hàng.
  - Server chưa có xử lý API cho việc người thắng xác nhận thanh toán (`PAID`) hoặc bỏ nhận hàng chịu phí phạt 40% (`CANCELED`).
  - **Hướng vá:** Bổ sung nghiệp vụ + controller endpoint thanh toán/từ bỏ nhận hàng ở Server và chỉ cộng `creditSellerRevenue` khi người thắng thanh toán thành công.
- [ ] **[P1 - Cao] [Hợp đồng / Đồng thời] `ControllerHelper.toAuctionMap` & `toItemMap` thiếu thuộc tính con của `Item` và chưa dùng `Auction.getSnapshot()`:**
  - `toAuctionMap` đang đọc rời rạc `currentPrice`, `currentWinnerId`, `totalBids`, `minNextBid()` ngoài `Auction.getLock()` thay vì dùng `auction.getSnapshot()`.
  - `toItemMap` và `toAuctionMap` chưa trả các thuộc tính riêng của `Electronics`, `Art`, `Vehicle` và trường ảnh của `Item`.
  - **Hướng vá:** Dùng `auction.getSnapshot()` trong `toAuctionMap` và bổ sung đầy đủ `attributes` + thông tin ảnh vào DTO trả về.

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
