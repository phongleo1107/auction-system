# Online Auction System (Hệ thống Đấu giá Trực tuyến)

## 1. Mô tả bài toán và phạm vi hệ thống

**Online Auction System** là hệ thống đấu giá trực tuyến xây dựng bằng **Java 17** theo kiến trúc **Client – Server**. Hệ thống cho phép người dùng đăng ký, đăng nhập, quản lý hồ sơ và ví tiền, đăng sản phẩm đấu giá, tham gia đặt giá thủ công hoặc tự động (Auto-Bid), và theo dõi biến động giá theo thời gian thực.

Server xử lý toàn bộ logic nghiệp vụ, lưu trữ dữ liệu **In-Memory (`ConcurrentHashMap`)** qua tầng DAO và giao tiếp với nhiều Client đồng thời qua **TCP Socket + JSON (NDJSON với Gson)**. Client sử dụng **JavaFX** cung cấp giao diện đồ họa trực quan.

### Phạm vi hệ thống

* Quản lý tài khoản người dùng, xác thực mật khẩu và hồ sơ cá nhân (`Profile`, nạp tiền, đổi mật khẩu).
* Phân quyền người dùng theo vai trò: `NORMAL` (vừa mua vừa bán) và `ADMIN` (quản trị hệ thống).
* Quản lý sản phẩm đấu giá theo danh mục (`Electronics`, `Art`, `Vehicle`, `OtherItem`).
* Tạo phiên, tìm kiếm, lọc theo trạng thái/danh mục và theo dõi phiên đấu giá.
* Đặt giá thủ công và đặt giá tự động (Auto-Bid) an toàn đa luồng.
* Vòng đời phiên tự động (State Machine: `PENDING` → `RUNNING` → `FINISHED` / `CANCELED` / `PAID`) và cơ chế **Anti-Sniping** gia hạn phút chót.
* Broadcast cập nhật giá, gia hạn thời gian, kết thúc phiên và biểu đồ biến động giá theo thời gian thực.
* Hỗ trợ nhiều Client kết nối và đấu giá đồng thời tới Server qua localhost hoặc mạng LAN.

---

## 2. Công nghệ sử dụng, môi trường chạy và yêu cầu cài đặt

### Công nghệ sử dụng

| Thành phần | Công nghệ / Phiên bản |
| --- | --- |
| Ngôn ngữ lập trình | Java 17 (`maven.compiler.release=17`) |
| Giao diện người dùng | JavaFX 21.0.2 (FXML + CSS) |
| Build & quản lý phụ thuộc | Apache Maven 3.9+ |
| Giao tiếp mạng | TCP Socket (NDJSON, mỗi dòng 1 JSON message) |
| Thư viện JSON | Gson 2.10.1 |
| Lưu trữ dữ liệu | In-Memory (`InMemory*Dao` + `ConcurrentHashMap`) |
| Bảo mật | SHA-256 + Salt (`PasswordEncoder`), phân quyền `AuthLevel` (`PUBLIC` / `USER` / `ADMIN`) |
| Kiểm thử tự động | JUnit 5 (`5.10.2`), Mockito (`5.12.0`) |
| Đóng gói | Maven Shade Plugin (`server-jar`, `client-jar`, `client-jar-win`) |

### Yêu cầu môi trường & cài đặt

* **JDK 17** trở lên (đảm bảo biến môi trường `JAVA_HOME` và `java -version` trỏ đúng JDK 17+).
* **Apache Maven 3.9+** (`mvn -version`).
* Môi trường có giao diện đồ họa (Desktop / Display) để chạy ứng dụng **JavaFX Client**.
* Clone repository và chuyển về nhánh `main`:
  ```bash
  git clone <URL_GITHUB_REPOSITORY>
  cd auction-system
  git checkout main
  ```

---

## 3. Cấu trúc thư mục và các module chính

Chi tiết thiết kế xem thêm tại [`docs/packages.md`](docs/packages.md), [`docs/api-design.md`](docs/api-design.md) và [`docs/lock-ordering.md`](docs/lock-ordering.md).

```text
auction-system/
├── diagrams/                       # Sơ đồ Mermaid kiến trúc, luồng dữ liệu & tuần tự (ClassAndEntity, ServiceAndDao, NetworkAndServer, JavaFXClient)
├── docs/                           # Tài liệu thiết kế (packages, api-design, lock-ordering, PRD)
├── pom.xml                         # Cấu hình Maven, JavaFX 21, Gson, JUnit 5, Mockito, Shade profiles
├── README.md                       # Tài liệu hướng dẫn build, chạy và demo hệ thống
└── src/
    ├── main/
    │   ├── java/com/team/auction/
    │   │   ├── bootstrap/          # DataSeeder: tự động nạp dữ liệu mẫu khi Server khởi động
    │   │   ├── client/             # JavaFX Client: ClientApp, Launcher, ClientModel, ServerConnection, Controllers
    │   │   ├── config/             # AppConfig: cấu hình cổng Server, giới hạn luồng, tham số Anti-Sniping
    │   │   ├── controller/         # Adapter Controller phía Server (User, Auction, Bid, Admin)
    │   │   ├── model/              # Entity (User, Item, Auction, BidTransaction, AutoBid), Enums, Exception, Factory, Observer
    │   │   ├── persistence/dao/    # Giao diện *Dao và cài đặt InMemory*Dao dùng ConcurrentHashMap
    │   │   ├── protocol/           # ActionType, Request, Response, ResponseStatus
    │   │   ├── security/           # PasswordEncoder (băm SHA-256 + salt ngẫu nhiên)
    │   │   ├── server/             # ServerMain, ClientHandler, RequestRouter, Session, command/, AuctionEventManager
    │   │   ├── service/            # Logic nghiệp vụ: UserManager, ItemManager, AuctionManager, BidManager
    │   │   └── util/               # AppLogger, IdGenerator, JsonHelper, MoneyHelper
    │   └── resources/
    │       ├── css/                # style.css
    │       ├── fxml/               # 7 màn hình JavaFX (login, register, profile, auction_list, bidding, seller_dashboard, admin_panel)
    │       └── images/             # Hình ảnh minh họa sản phẩm và logo
    └── test/java/com/team/auction/ # Unit test & Integration test (JUnit 5 + Mockito)
```

---

## 4. Câu lệnh dòng lệnh để build, kiểm thử và chạy chương trình

### Biên dịch và chạy kiểm thử tự động

```bash
mvn -B test
```

### Chạy trực tiếp bằng Maven (khuyên dùng khi phát triển)

* **Chạy Server:**
  ```bash
  mvn exec:java
  ```
* **Chạy Client (JavaFX):**
  ```bash
  mvn javafx:run
  ```

### Đóng gói và chạy bằng file `.jar`

* **Đóng gói Server JAR (`target/server.jar`) và Client JAR (`target/client.jar`):**
  ```bash
  mvn package -Pserver-jar
  mvn package -Pclient-jar
  ```
  *(Nếu đóng gói Client để chạy trên Windows, dùng thêm profile `-Pclient-jar-win` để tạo `target/client-win.jar`.)*

* **Chạy từ file `.jar`:**
  ```bash
  java -jar target/server.jar
  java -jar target/client.jar
  ```

---

## 5. Hướng dẫn chạy Server / Client theo thứ tự cụ thể

1. **Bước 1 – Khởi động Server trước:**
   Mở terminal tại thư mục gốc dự án và chạy:
   ```bash
   mvn exec:java
   ```
   Server mặc định lắng nghe trên `0.0.0.0:8888` (có thể thay đổi qua biến môi trường `SERVER_PORT`), tự động chạy `DataSeeder` nạp tài khoản và phiên đấu giá mẫu, đồng thời bật `lifecycleScheduler` theo dõi trạng thái phiên.

2. **Bước 2 – Khởi động Client thứ nhất:**
   Mở một cửa sổ terminal mới tại thư mục gốc dự án và chạy:
   ```bash
   mvn javafx:run
   ```
   Tại màn hình đăng nhập, nhập địa chỉ Server (`localhost` nếu chạy cùng máy hoặc IP LAN của máy chạy Server) và cổng `8888`.

3. **Bước 3 – Khởi động thêm nhiều Client (để kiểm thử đặt giá đồng thời & cập nhật realtime):**
   Mở thêm một hoặc nhiều terminal khác và tiếp tục chạy `mvn javafx:run` (hoặc `java -jar target/client.jar`), đăng nhập bằng các tài khoản khác nhau để kiểm chứng cơ chế broadcast realtime, hoàn tiền khi bị vượt giá, Auto-Bid và Anti-Sniping.

### Tài khoản mẫu (tự động nạp bởi `DataSeeder`)

| Vai trò | Username | Password | Ghi chú |
| --- | --- | --- | --- |
| `ADMIN` | `admin` | `admin123` | Truy cập bảng điều khiển `Quản trị` |
| `NORMAL` | `alice` | `alice123` | Seller mẫu (có sẵn sản phẩm & phiên đấu giá) |
| `NORMAL` | `bob` | `bob123` | Bidder mẫu (có sẵn số dư trong ví) |

---

## 6. Danh sách chức năng đã hoàn thành

* **Xác thực & Quản lý tài khoản:** Đăng ký, đăng nhập, đăng xuất, đổi mật khẩu, băm mật khẩu `SHA-256` + salt, phân quyền `NORMAL` và `ADMIN`, chặn đăng nhập và tự động đẩy `FORCE_LOGOUT` khi tài khoản bị khóa.
* **Ví tiền & Giao dịch an toàn luồng:** Nạp tiền (`TOP_UP`), kiểm tra số dư, tạm giữ tiền nguyên tử (`tryReserve`), tự động hoàn tiền (`release`) cho người bị vượt giá và ghi nhận doanh thu người bán.
* **Quản lý sản phẩm & phiên đấu giá (Seller Dashboard):** Tạo sản phẩm theo 4 danh mục (`Electronics`, `Art`, `Vehicle`, `OtherItem`) qua `ItemFactory`, mở phiên đấu giá mới, xem và đóng phiên của bản thân.
* **Khám phá & theo dõi phiên đấu giá:** Xem danh sách phiên, lọc theo trạng thái/danh mục, tìm kiếm theo từ khóa/ID, xem chi tiết phiên.
* **Đặt giá thủ công & Auto-Bid:** Đặt giá theo bước giá tối thiểu (`minBidStep`), cấu hình/hủy Auto-Bid tự động nâng giá an toàn đa luồng (không deadlock, không lost update, giải quyết nhanh nhiều bước nhảy).
* **Vòng đời phiên & Anti-Sniping:** Tự động chuyển trạng thái `PENDING` → `RUNNING` → `FINISHED` / `CANCELED`; tự động gia hạn thời gian khi có lượt đặt giá ở những giây cuối.
* **Cập nhật thời gian thực (Realtime Push):** Đẩy tức thời các sự kiện `BID_PLACED`, `AUCTION_EXTENDED`, `AUCTION_CLOSED`, `FORCE_LOGOUT` tới các Client đang theo dõi phiên; cập nhật bảng lịch sử đặt giá và biểu đồ biến động giá trực tiếp.
* **Quản trị hệ thống (Admin Panel):** Tìm kiếm người dùng, khóa/mở khóa tài khoản (`BAN_USER` / `UNBAN_USER`), đóng cưỡng bức phiên đấu giá (`ADMIN_CLOSE_AUCTION`).

---

## 7. Video demo

* **Link video demo:** [Đang cập nhật]
* **Thời lượng:** 4 – 6 phút
* **Nội dung thể hiện trong video:**
  * Cách khởi động Server và mở nhiều JavaFX Client kết nối đồng thời.
  * Trình diễn các luồng chức năng chính: đăng ký/đăng nhập, quản lý hồ sơ & nạp tiền, tạo sản phẩm & phiên đấu giá (Seller), tìm kiếm/lọc & đặt giá (Bidder), quản trị khóa tài khoản & đóng phiên (Admin).
  * Các tình huống kỹ thuật trọng tâm: đặt giá đồng thời nhiều Client (concurrent bidding), hoàn tiền người bị vượt giá, Auto-Bid, Anti-Sniping gia hạn phút chót, cập nhật realtime (`BID_PLACED`, `AUCTION_EXTENDED`, `AUCTION_CLOSED`, `FORCE_LOGOUT`) và xử lý lỗi đầu vào/nghiệp vụ.

---

## Phân công nhiệm vụ thành viên

* **Nguyễn Văn Toàn:** Model (`entity`, `enums`, `exception`, `factory`, `observer`), `AppConfig`, `PasswordEncoder` và `DataSeeder`.
* **Lê Hải Phong:** Lưu trữ In-Memory (`persistence/dao`), logic nghiệp vụ (`service/`, `controller/`), kiểm thử (JUnit 5 + Mockito) và tài liệu (`docs/`, `README.md`).
* **Vũ Hoàng Anh:** Network protocol (`protocol/`), Server (`ServerMain`, `RequestRouter`, `Session`, `command/`), `ClientHandler` và broadcast realtime (`AuctionEventManager`).
* **Nguyễn Đình Tú:** Giao diện (FXML + CSS), Client JavaFX (`client/` — `ClientModel`, `ServerConnection`, các Controller, biểu đồ giá) và video demo.
