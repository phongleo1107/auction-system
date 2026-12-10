# TIEN_DO – Phân Công Công Việc Theo Scope Refactor (In-Memory + JSON Socket)

Ưu tiên hoàn thành độc lập trong phạm vi package/file của từng thành viên. Trước khi sửa đổi API công khai hoặc protocol liên quan đến thành viên khác, cần thống nhất hợp đồng dữ liệu trước.

---

## 1. Nguyễn Văn Toàn – Model, Cấu hình, Bảo mật & DataSeeder

### Công việc tổng quan

Chuẩn hóa toàn bộ tầng `model/` (Entity, Enum, Exception, Factory, Observer), `config/`, `security/` và `bootstrap/`. Đảm bảo tính đóng gói, kế thừa, đa hình và invariant dữ liệu dùng `BigDecimal`.

### Output rõ ràng

- Bộ `model/entity/`, `model/enums/`, `model/exception/`, `model/factory/`, `model/observer/` hoàn chỉnh, loại bỏ `factory/ItemFactory` bị trùng.
- `AppConfig` quản lý port và thông số Anti-Sniping tập trung.
- `PasswordEncoder` hash + verify mật khẩu bằng SHA-256 + salt.
- `DataSeeder` tự động nạp tài khoản mẫu (`admin`/`admin123`, user mẫu), item và phiên đấu giá khi Server khởi động.

### Công việc rõ ràng (Task list)

- [x] Rà soát `Entity`, `User`, `Item` (`Electronics`, `Art`, `Vehicle`, `OtherItem`), `Auction`, `BidTransaction`, `AutoBid`; chuyển toàn bộ giá/số dư từ `double` sang `BigDecimal`.
- [x] Thay mô hình kế thừa `Bidder`/`Seller`/`Admin` bằng `User` + enum `Role` (`NORMAL`, `ADMIN`) và `UserStatus` (`ACTIVE`, `BANNED`); bổ sung `tryReserve(BigDecimal)`, `release(BigDecimal)` và `addRevenue(BigDecimal)` an toàn luồng.
- [x] Hoàn thiện `Auction` (`placeBid(...)`, `transitionTo(...)`, `extend(int)`, `minNextBid()`, `isActive()`, `getRemainingSeconds()`, `isInSnipingWindow(int)`, khóa `ReentrantLock` `transient` an toàn khi giải tuần tự JSON) kiểm tra trạng thái phiên, bước giá tối thiểu, chặn người bán tự đặt giá và cập nhật đồng bộ giá hiện tại, người dẫn đầu, tổng lượt bid.
- [x] Bổ sung `AuctionStatus`, `BidStatus`, `ItemCategory`, `ItemCondition` và các exception `InsufficientBalanceException`, `IllegalAuctionStateException` (đầy đủ `serialVersionUID`).
- [x] Gộp và chuẩn hóa `ItemFactory` về `model/factory/ItemFactory.java`; xóa file trùng ở `factory/ItemFactory.java`.
- [x] Tạo `model/observer/AuctionObserver` cho các sự kiện `onBidPlaced`, `onAuctionExtended`, `onAuctionClosed`.
- [x] Tạo `config/AppConfig.java` chứa `SERVER_PORT`, `SERVER_MAX_THREADS`, `SNIPING_THRESHOLD_SECONDS`, `SNIPING_EXTENSION_SECONDS`, `LIFECYCLE_TICK_SECONDS`.
- [x] Tạo `security/PasswordEncoder.java` hash và kiểm tra mật khẩu với salt ngẫu nhiên.
- [x] Tạo `bootstrap/DataSeeder.java` seed sẵn `admin`, `alice`, `bob` (có sẵn số dư), các item thuộc 3 loại và phiên đấu giá đang chạy/sắp chạy; đảm bảo idempotent.
- [x] Viết/cập nhật unit test và integration test cho tầng `model/`, `config/`, `security/` và `bootstrap/` (`PasswordEncoderTest`, `UserWalletTest`, `EntityIdentityTest`, `ItemFactoryTest`, `AuctionModelTest`, `BidAndAutoBidTest`, `DataSeederTest`, `AuctionLifecycleIntegrationTest`).

> **Tổng kết Mục 1:** Hoàn thành 10/10 hạng mục, chuẩn hóa Javadoc tiếng Việt (Mục tiêu – Lý do – Triển khai), 0 cảnh báo `javac --release 17 -Xlint:all -Werror`.

### Cần sửa

- [x] **[P1 - Cao] [Đồng thời] `User.status` không `volatile`:** Đã thêm `volatile` cho `status`, `role`, `email`, `username`, `fullName` trong `User.java` (PR #66).
- [ ] **[P1 - Cao] [Đồng thời] Ảnh chụp trạng thái `Auction` không nhất quán:** `minNextBid()`, `getCurrentPrice()`, `getTotalBids()` đọc rời nhau ngoài khóa `L1`. Thêm hàm lấy snapshot (giá, người dẫn đầu, tổng bid, `endTime`, `minNextBid`) trong `lock` để `ControllerHelper` và `AuctionEventManager` dùng.
- [ ] **[P2 - Trung bình] [Hợp đồng] Khóa `attributes` của `ItemFactory`:** chốt và ghi rõ danh sách khóa (`brand`, `model`, `warrantyMonths`, `artist`, ...) để Controller và Client gửi đúng; bổ sung test `ItemFactoryTest`.

### Trọng tâm vấn đáp

- Quan hệ kế thừa giữa `Entity`, `User`, `Item` và cách áp dụng Factory Method, Observer Pattern.
- Vì sao dùng `BigDecimal` cho tiền tệ và cách `User.tryReserve` + `Auction.placeBid` giữ invariant dữ liệu.
- Cơ chế hash + salt trong `PasswordEncoder` và vai trò của `DataSeeder` khi dùng lưu trữ In-Memory.

---

## 2. Lê Hải Phong – Lưu trữ In-Memory, Nghiệp vụ, Tài liệu & Kiểm thử

### Công việc tổng quan

Xây dựng tầng `persistence/dao/` In-Memory (`ConcurrentHashMap`), tách và hoàn thiện tầng `service/` + `controller/` server-side, phụ trách kiểm thử (JUnit 5 + Mockito) và tài liệu dự án (`docs/`, `README.md`).

### Output rõ ràng

- Hệ thống DAO Interface + `InMemory*Dao` (`ConcurrentHashMap`) cho `User`, `Item`, `Auction`, `BidTransaction`, `AutoBid`.
- 4 Service (`UserManager`, `ItemManager`, `AuctionManager`, `BidManager`) và 4 Controller (`UserController`, `AuctionController`, `BidController`, `AdminController`) hoạt động đầy đủ, không còn `TODO`.
- Bộ test JUnit 5 + Mockito bao phủ nghiệp vụ, đặt giá đồng thời, Auto-Bid, Anti-Sniping và quyền Admin.
- Hoàn thiện `README.md` và tài liệu kiến trúc/API trong `docs/`.

### Công việc rõ ràng (Task list)

- [x] Tạo các interface DAO (`UserDao`, `ItemDao`, `AuctionDao`, `BidTransactionDao`, `AutoBidDao`) và implementation `InMemory*Dao` dùng `ConcurrentHashMap`.
- [x] Xây dựng `UserManager`: đăng ký (kiểm tra email, mật khẩu >= 6 ký tự, trùng username/email), đăng nhập qua `PasswordEncoder`, đổi mật khẩu, nạp tiền, khóa/mở khóa tài khoản (Admin).
- [x] Xây dựng `ItemManager`: tạo sản phẩm qua `ItemFactory`, lấy danh sách sản phẩm theo Seller.
- [x] Hoàn thiện `AuctionManager`: tạo phiên, lọc/tìm kiếm phiên, lịch sử phiên của Seller/Bidder, scheduler tự chuyển trạng thái (`PENDING` → `RUNNING` → `FINISHED`), chốt người thắng và đóng cưỡng bức (Admin).
- [x] Xây dựng `BidManager`: đặt giá thủ công, xử lý Auto-Bid (tự nâng giá theo mức tối đa), Anti-Sniping (gia hạn phiên ở giây cuối), hoàn tiền người bị vượt giá và phát sự kiện tới `AuctionObserver`.
- [x] Tạo lớp adapter `controller/` (`UserController`, `AuctionController`, `BidController`, `AdminController`) chuyển `Request` → gọi `service/` → trả `Response`.
- [x] Bổ sung `org.mockito:mockito-core` vào `pom.xml`; viết unit test cho `UserManager`, `ItemManager`, `AuctionManager`, `BidManager` và kịch bản nhiều luồng đặt giá đồng thời.
- [x] Chạy `mvn -B test`, đảm bảo toàn bộ test xanh và không còn test `TODO`.
- [x] Cập nhật `README.md` (mô tả, công nghệ, hướng dẫn chạy Server/Client, danh sách chức năng) và tài liệu trong `docs/` (sơ đồ package, API protocol).

### Cần sửa

- [ ] **[P0 - Nghiêm trọng] [Bảo mật] Chặn tự đăng ký `ADMIN`:** `UserController.register` đang đọc `role` từ payload (route `PUBLIC`). Bỏ qua `role` ở `REGISTER`, luôn tạo `Role.NORMAL`; cập nhật `docs/api-design.md` và test.
- [ ] **[P0 - Nghiêm trọng] [Bảo mật] Chặn tự cấp tiền lúc đăng ký:** `balance` lấy từ payload không giới hạn. Bỏ hoặc đặt trần rõ ràng cho `balance` ban đầu và `TOP_UP`; ghi chú trong docs nếu giữ cho mục đích demo.
- [ ] **[P1 - Cao] [Bug] Khóa tài khoản ở tầng nghiệp vụ:** khi `UserManager.setBanned(userId, true)` thành công, tắt toàn bộ `AutoBid` active của user (thêm `AutoBidDao.deactivateAllByBidder(bidderId)` + `BidManager.cancelAllAutoBids(bidderId)`); chặn `BANNED` ở `TOP_UP`, `CREATE_ITEM`, `CREATE_AUCTION`, `CLOSE_MY_AUCTION`; chốt với nhóm cách xử lý bid đang dẫn đầu của user bị khóa (giữ bid hay hủy bid và hoàn tiền `release`). Bổ sung test trong `UserManagerTest`, `BidManagerTest`, `ServerControllerTest`.
- [ ] **[P1 - Cao] [Đồng thời] Ghi lịch sử bid ngoài khóa `L1`:** trong `BidManager.executeSingleBid`, `markPreviousBidsOutbid`, `bidDao.save`, `notifyBidPlaced` chạy sau khi nhả `L1` nên 2 bid sát nhau có thể lưu sai thứ tự/`OUTBID`. Đảm bảo thứ tự ghi tuần tự theo thứ tự `placeBid` (không vi phạm `docs/lock-ordering.md`) và truyền snapshot giá của đúng bid vào `AuctionObserver`. Thêm test đồng thời kiểm tra `OUTBID` đúng 1 bid `VALID`.
- [ ] **[P1 - Cao] [Đồng thời] `AuctionManager.createAuction` kiểm tra trùng rồi mới lưu, không có khóa:** 2 request đồng thời cho cùng `itemId` có thể tạo 2 phiên `PENDING`/`RUNNING`. Bọc bước kiểm tra + `auctionDao.save` bằng khóa chung (hoặc theo `itemId`) và thêm test đa luồng.
- [ ] **[P2 - Trung bình] [Bug] Nâng giá của chính người dẫn đầu:** `tryReserve(amount)` giữ toàn bộ giá mới nên số dư đủ phần chênh vẫn bị từ chối. Chỉ giữ phần chênh khi `bidderId` đang dẫn đầu.
- [ ] **[P2 - Trung bình] [Hợp đồng] Key payload Client–Server:** `CREATE_ITEM` đọc `attributes` nhưng Client gửi `brand`/`model`/`imageUrl` ở mức ngoài (đang bị bỏ); `SET_AUTO_BID` Client gửi `step` Server không đọc; `minBidStep` đã sửa phía `SellerDashboardController` (`CREATE_AUCTION`). Chốt hợp đồng với Nguyễn Đình Tú, cập nhật `ControllerHelper`, `docs/api-design.md` và thêm test hợp đồng payload cho `AuctionController`/`BidController`.
- [ ] **[P3 - Thấp] [Tài liệu] `docs/packages.md`:** sửa dòng "`ServerMain` chưa gọi `startLifecycleScheduler()`" (code đã gọi) và cập nhật sơ đồ nếu thêm hàm mới.

### Trọng tâm vấn đáp

- Thiết kế phân tầng `Controller → Service → DAO` và lợi ích của `InMemory*Dao` khi cần nâng cấp lên DB thật.
- Cách xử lý đồng thời (thread-safety, tránh lost update/deadlock) khi nhiều người đặt giá hoặc Auto-Bid kích hoạt cùng lúc.
- Cách hoạt động của vòng đời phiên tự động (State Machine) và quy tắc Anti-Sniping.

---

## 3. Vũ Hoàng Anh – Network Protocol, Server Routing & Broadcast Realtime

### Công việc tổng quan

Chuyển giao thức mạng từ Java Serialization sang JSON (`Gson`), xây dựng bộ định tuyến `RequestRouter` + phân quyền `AuthLevel` trên Server, quản lý `Session` và đẩy thông báo realtime qua `AuctionEventManager`.

### Output rõ ràng

- `pom.xml` tích hợp `com.google.code.gson:gson`; `protocol/` (`ActionType`, `Request`, `Response`, `ResponseStatus`) chuẩn hóa.
- `ServerMain`, `ClientHandler`, `RequestRouter`, `Session`, `command/` (`CommandHandler`, `AuthLevel`) chạy ổn định, hỗ trợ nhiều Client qua LAN.
- `AuctionEventManager` phát broadcast realtime (`BID_PLACED`, `AUCTION_EXTENDED`, `AUCTION_CLOSED`) tới các Client đang theo dõi.
- `NetworkTest` kiểm chứng kết nối, xác thực, phân quyền, broadcast và ngắt kết nối an toàn.

### Công việc rõ ràng (Task list)

- [x] Thêm `com.google.code.gson:gson` vào `pom.xml` và tạo `util/JsonHelper.java` cấu hình `Gson` (hỗ trợ `LocalDateTime`, `BigDecimal`).
- [x] Chuẩn hóa `protocol/`: `ActionType`, `ResponseStatus`, `Request`, `Response` dạng JSON (1 dòng JSON = 1 message trên TCP Socket).
- [x] Tạo `server/Session.java` lưu trạng thái đăng nhập (`userId`, `username`, `role`) gắn liền với từng `ClientHandler`; không tin `username` gửi kèm ở payload đặt giá.
- [x] Tạo `server/command/AuthLevel.java` (`PUBLIC`, `USER`, `ADMIN`), `CommandHandler.java` và `server/RequestRouter.java` map `ActionType` → handler kèm kiểm tra quyền.
- [x] Cập nhật `ClientHandler.java` đọc/ghi JSON theo dòng (`BufferedReader`/`PrintWriter`), đồng bộ hóa `send(...)` và dọn dẹp observer/session khi Client ngắt kết nối.
- [x] Tạo `server/ServerMain.java` gọi `DataSeeder.run()`, khởi động scheduler vòng đời phiên, bind IP/port rõ ràng để máy trong LAN kết nối được.
- [x] Tạo `server/observer/AuctionEventManager.java` implement `AuctionObserver` để fan-out sự kiện realtime cho các `ClientHandler` đang subscribe phiên.
- [x] Cập nhật `NetworkTest.java` kiểm thử luồng kết nối, login, chặn request sai quyền (`ADMIN` vs `USER`), đặt giá nhận broadcast trên nhiều Client và ngắt kết nối không làm sập Server.

### Cần sửa

- [x] **[P0 - Nghiêm trọng] [Bug] User bị khóa vẫn giữ `Session`:** trong `RequestRouter.route(Request, Session)`, với route `USER`/`ADMIN` tra lại `UserManager.findById(session.getUserId())`; nếu `UserStatus.BANNED` thì `session.logout()` và trả `Response.error(..., "Tài khoản đã bị khóa")`. Khi `BAN_USER` thành công, tìm các `ClientHandler` có `Session.userId` trùng, đẩy push `FORCE_LOGOUT` (thêm vào `ActionType`, ghi vào `docs/api-design.md`), xóa `Session` và hủy subscribe `AuctionEventManager`. Bổ sung kịch bản vào `NetworkTest`.
- [x] **[P1 - Cao] [Realtime] Push `BID_PLACED` dùng giá lúc gửi:** `AuctionEventManager.onBidPlaced` đọc `auction.getCurrentPrice()` ngoài khóa nên có thể lệch `amount` của bid. Dùng snapshot từ Phong/Toàn và đảm bảo Client nhận push đúng thứ tự.
- [x] **[P1 - Cao] [Đồng thời] `ClientHandler.out` không `volatile`:** `send()` từ luồng observer có thể thấy `out == null` và bỏ push. `PrintWriter` nuốt lỗi gửi nên Client chết không bị loại khỏi subscriber; kiểm tra `checkError()`/đóng kết nối và gọi `unsubscribeAll`. Giới hạn độ dài dòng NDJSON đọc vào.
- [x] **[P2 - Trung bình] [Server] Giới hạn 32 Client:** `Executors.newFixedThreadPool(SERVER_MAX_THREADS)` mỗi kết nối chiếm 1 luồng nên Client thứ 33 trở đi xếp hàng vô hạn, nhánh từ chối không bao giờ chạy. Chuyển sang giải pháp không chặn luồng theo kết nối (hoặc trả `ERROR` rõ ràng khi hết chỗ) và test mở nhiều kết nối.

### Trọng tâm vấn đáp

- Vì sao chuyển từ `ObjectInputStream`/`ObjectOutputStream` sang JSON (`Gson`) qua TCP Socket.
- Luồng xử lý một request từ `ClientHandler` → `RequestRouter` (check `Session` & `AuthLevel`) → `Controller` → `Service` → `Response`.
- Cơ chế `AuctionEventManager` broadcast sự kiện realtime mà không gây nghẽn hay xung đột ghi Socket.

---

## 4. Nguyễn Đình Tú – Giao diện (FXML + CSS), Client JavaFX & Video Demo

### Công việc tổng quan

Thiết kế giao diện JavaFX hiện đại với FXML + `style.css`, xây dựng tầng `client/` (`ClientModel`, `ServerConnection`, các Controller) kết nối thật với Server JSON, hoàn thiện biểu đồ giá realtime và quay video demo.

### Output rõ ràng

- Bộ giao diện đầy đủ: `login.fxml`, `register.fxml`, `profile.fxml`, `auction_list.fxml`, `bidding.fxml`, `seller_dashboard.fxml`, `admin_panel.fxml` và `css/style.css`.
- `ServerConnection` + `ClientModel` giao tiếp JSON bất đồng bộ, cập nhật UI an toàn trên JavaFX Application Thread.
- Phòng đấu giá có đếm ngược, đặt giá thủ công, Auto-Bid, lịch sử bid và **Line Chart** biến động giá realtime.
- Video demo đầy đủ luồng Normal User (Bidder/Seller), Admin và kết nối nhiều Client cùng lúc.

### Công việc rõ ràng (Task list)

- [x] Xây dựng `client/network/ServerConnection.java` (1 reader thread đọc JSON từ Socket, `send()` đồng bộ) và `client/model/ClientModel.java` (cache user/auctions, đồng bộ response & đăng ký push handler).
- [x] Tạo `css/style.css` và các tiện ích `PasswordToggle`, `MoneyInputFormatter` (format số dư/giá theo dấu phẩy).
- [x] Hoàn thiện `LoginController` (`login.fxml`) và `RegisterController` (`register.fxml`): validate định dạng email, mật khẩu >= 6 ký tự, số dư > 0 và gọi `LOGIN`/`REGISTER` tới Server.
- [x] Tạo `ProfileController` (`profile.fxml`): hiển thị họ tên, username, vai trò, email, số dư, doanh thu và chức năng đổi mật khẩu / nạp tiền.
- [x] Nâng cấp `AuctionListController` (`auction_list.fxml`): bỏ dữ liệu hard-code, hiển thị danh sách phiên thật từ Server, bộ lọc theo trạng thái & loại sản phẩm, tìm kiếm theo tên/ID, nút `Tạo phiên`, `Refresh` và nút `Quản trị` (chỉ hiện với `ADMIN`).
- [x] Tạo `BiddingController` (`bidding.fxml`): hiển thị thông tin phiên, đếm ngược thời gian, đặt giá thủ công, cài Auto-Bid, thông báo thắng phiên, bảng lịch sử bid và `LineChart` cập nhật realtime khi nhận push từ Server.
- [x] Tạo `SellerDashboardController` (`seller_dashboard.fxml`): form thêm sản phẩm mới, bảng sản phẩm của tôi, bảng phiên của tôi (hỗ trợ đóng phiên) và form tạo phiên đấu giá mới.
- [x] Tạo `AdminPanelController` (`admin_panel.fxml`): tab quản lý người dùng (tìm kiếm, khóa/mở khóa TK) và tab quản lý phiên đấu giá (tìm kiếm, đóng cưỡng bức phiên).
- [ ] Rà soát toàn bộ luồng điều hướng, đảm bảo mọi cập nhật UI từ luồng mạng đều bọc trong `Platform.runLater(...)`; quay video demo các luồng chính.

### Cần sửa

- [ ] **[P1 - Cao] [UI] Phòng đấu giá hiển thị sai (`BiddingController`, `bidding.fxml`):**
  - `Bước nhảy tối thiểu` luôn `0 VNĐ` vì Client đọc key `minBidIncrement` trong khi Server trả `minBidStep`; đọc đúng `minBidStep`. Hệ quả: `validateManualBid` rơi về bước 1 VNĐ và báo sai kiểu `Giá đặt tối thiểu phải từ 14,000,001 VNĐ!` khi giá hiện tại đã `20,000,000 VNĐ`; dùng `minNextBid` Server trả làm mức tối thiểu.
  - Xóa/cập nhật thông báo lỗi cũ của ô đặt giá khi nhận push `BID_PLACED`.
  - Biểu đồ giá: `CategoryAxis` nhãn giờ theo giây nên nhiều bid cùng giây dồn thành một cột dọc, và 2 Client mở cùng phiên vẽ khác nhau. Đổi sang trục số thứ tự bid hoặc `NumberAxis` theo thời gian, và nạp lại lịch sử bằng `BID_HISTORY` khi mở phòng.
- [ ] **[P1 - Cao] [UI] Xử lý `FORCE_LOGOUT` (Server do Vũ Hoàng Anh phát):** `ClientModel` xóa user, hiện `Tài khoản đã bị khóa` và quay về `login.fxml`; vô hiệu hóa form đặt giá/Auto-Bid khi tài khoản bị khóa.
- [ ] **[P2 - Trung bình] [Hợp đồng] Payload Client:** `CREATE_ITEM` đưa `brand`, `model` vào `attributes` (hoặc theo hợp đồng chốt với Lê Hải Phong); bỏ/đổi `imageUrl` nếu Server chưa hỗ trợ; `SET_AUTO_BID` bỏ `step` hoặc dùng theo hợp đồng mới.

### Trọng tâm vấn đáp

- Kiến trúc tầng Client (`FXML/Controller ↔ ClientModel ↔ ServerConnection`) và lý do không gọi Socket trực tiếp trên JavaFX Application Thread.
- Cách nhận sự kiện push realtime từ Server để cập nhật giá, đếm ngược và `LineChart` ngay lập tức.
- Cách phân quyền hiển thị giao diện giữa Normal User (Bidder/Seller) và Admin.
