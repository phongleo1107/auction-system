# Online Auction System (Hệ thống Đấu giá Trực tuyến)

## Mô tả

Online Auction System là hệ thống đấu giá trực tuyến được xây dựng bằng Java 17 theo mô hình **Client – Server**. Hệ thống cho phép người dùng đăng ký, đăng nhập, quản lý hồ sơ & ví tiền, đăng sản phẩm đấu giá, tham gia đặt giá thủ công hoặc tự động (Auto-Bid), và theo dõi biến động giá theo thời gian thực. Server xử lý logic nghiệp vụ, lưu trữ dữ liệu **In-Memory (`ConcurrentHashMap`)** qua tầng DAO, và giao tiếp với nhiều Client đồng thời bằng **TCP Socket + JSON (Gson)**. Client sử dụng **JavaFX** để cung cấp giao diện đồ họa.

---

## Phạm vi hệ thống

* Quản lý tài khoản người dùng & hồ sơ (`Profile`, nạp tiền, đổi mật khẩu).
* Phân quyền người dùng: `NORMAL` (vừa mua vừa bán) và `ADMIN` (quản trị).
* Quản lý sản phẩm đấu giá (`Electronics`, `Art`, `Vehicle`, `OtherItem`).
* Tạo, tìm kiếm, lọc và theo dõi phiên đấu giá.
* Đặt giá thủ công & Auto-Bid.
* Vòng đời phiên tự động (State Machine) & Anti-Sniping (gia hạn phút chót).
* Broadcast cập nhật giá & biểu đồ biến động giá theo thời gian thực.
* Hỗ trợ nhiều Client kết nối đồng thời tới Server.

---

## Công nghệ sử dụng

| Thành phần | Công nghệ |
| --- | --- |
| Ngôn ngữ lập trình | Java 17 |
| Giao diện người dùng | JavaFX 21 (FXML + CSS) |
| Build tool | Maven 3.9+ |
| Giao tiếp mạng | TCP Socket (NDJSON) |
| Thư viện JSON | Gson 2.10.1 |
| Lưu trữ dữ liệu | In-Memory (`InMemory*Dao` + `ConcurrentHashMap`) |
| Bảo mật | SHA-256 + Salt (`PasswordEncoder`), `AuthLevel` (`PUBLIC`/`USER`/`ADMIN`) |
| Kiểm thử | JUnit 5, Mockito |
| Đóng gói chương trình | Maven Shade Plugin (`server-jar`, `client-jar`) |

---

## Yêu cầu

* JDK 17+
* Maven 3.9+

---

## Chạy ứng dụng

### Cách 1: Chạy trực tiếp bằng Maven (Khuyên dùng khi dev)

1. **Khởi động Server** (cổng `8888` mặc định, có thể đổi qua biến môi trường `SERVER_PORT`; tự seed dữ liệu mẫu khi chạy):
   ```bash
   mvn exec:java
   ```
2. **Khởi động Client (JavaFX)** trên một terminal khác:
   ```bash
   mvn javafx:run
   ```
   *(Có thể mở nhiều Client cùng lúc để test đặt giá đồng thời.)*

### Cách 2: Đóng gói và chạy bằng file `.jar`

```bash
mvn package -Pserver-jar
mvn package -Pclient-jar
java -jar target/server.jar
java -jar target/client.jar
```

### Kiểm thử tự động

```bash
mvn -B test
```

---

## Tài khoản mẫu (tự động nạp bởi `DataSeeder`)

| Vai trò | Username | Password | Ghi chú |
| --- | --- | --- | --- |
| `ADMIN` | `admin` | `admin123` | Mở được bảng điều khiển `Quản trị` |
| `NORMAL` | `alice` | `alice123` | Seller mẫu (có sẵn sản phẩm & phiên đấu giá) |
| `NORMAL` | `bob` | `bob123` | Bidder mẫu (có sẵn số dư trong ví) |

---

## Cấu trúc dự án

Xem chi tiết vai trò từng package và quy tắc phụ thuộc tại [`docs/packages.md`](docs/packages.md), giao thức tại [`docs/api-design.md`](docs/api-design.md) và thứ tự khóa tại [`docs/lock-ordering.md`](docs/lock-ordering.md).

```text
auction-system/
├── docs/                           # Tài liệu thiết kế (packages, api-design, lock-ordering)
├── pom.xml                         # Cấu hình Maven, Gson, Mockito, JavaFX, Shade
├── AGENT.md                        # Hướng dẫn quy tắc cho AI Agent
├── PRD.md                          # Yêu cầu & sơ đồ kiến trúc/lớp
├── TIEN_DO.md                      # Phân công công việc chi tiết theo thành viên
└── src/
    ├── main/
    │   ├── java/com/team/auction/
    │   │   ├── bootstrap/          # DataSeeder khởi tạo dữ liệu mẫu
    │   │   ├── client/             # JavaFX Client, ClientModel, ServerConnection, 7 Controllers
    │   │   ├── config/             # AppConfig (port, thông số Anti-Sniping)
    │   │   ├── controller/         # Adapter xử lý request nghiệp vụ phía Server
    │   │   ├── model/              # entity, enums, exception, factory, observer
    │   │   ├── persistence/dao/    # Interface *Dao và InMemory*Dao (ConcurrentHashMap)
    │   │   ├── protocol/           # ActionType, Request, Response, ResponseStatus
    │   │   ├── security/           # PasswordEncoder (SHA-256 + salt)
    │   │   ├── server/             # ServerMain, ClientHandler, RequestRouter, Session, command/, observer/
    │   │   ├── service/            # UserManager, ItemManager, AuctionManager, BidManager
    │   │   └── util/               # AppLogger, IdGenerator, JsonHelper, MoneyHelper
    │   └── resources/
    │       ├── css/                # style.css
    │       ├── fxml/               # 7 màn hình JavaFX (login, register, profile, auction_list, bidding, seller_dashboard, admin_panel)
    │       └── images/             # Tài nguyên hình ảnh
    └── test/java/com/team/auction/ # Unit & Integration test (JUnit 5 + Mockito)
```

---

## Phân công nhiệm vụ

* **Nguyễn Văn Toàn:** Model (`entity`, `enums`, `exception`, `factory`, `observer`), `AppConfig`, `PasswordEncoder` và `DataSeeder`.
* **Lê Hải Phong:** Tài liệu (`docs/`, `README.md`), lưu trữ In-Memory (`persistence/dao`), logic nghiệp vụ (`service/`, `controller/`) và kiểm thử (JUnit 5 + Mockito).
* **Vũ Hoàng Anh:** Network protocol (`protocol/`), Server (`ServerMain`, `RequestRouter`, `Session`, `command/`), `ClientHandler` và broadcast realtime (`AuctionEventManager`).
* **Nguyễn Đình Tú:** Giao diện (CSS và FXML), Client JavaFX (`client/` — `ClientModel`, `ServerConnection`, controllers, biểu đồ giá) và video demo.

---

## Danh sách các chức năng

> **Trạng thái hiện tại (trên nhánh `dev/phong`):** Tầng `model/`, `config/`, `security/`, `bootstrap/` (`DataSeeder`), `persistence/dao/` (`InMemory*Dao`), `service/` (`UserManager`, `ItemManager`, `AuctionManager`, `BidManager`), `controller/` (`UserController`, `AuctionController`, `BidController`, `AdminController`), `protocol/` và lõi `server/` (`ClientHandler`, `Session`, `AuctionEventManager`, `JsonHelper`) đã hoàn thiện (`mvn -B clean test`: 48/48 test xanh). Đăng ký route trong `RequestRouter` và giao diện JavaFX `client/` đang được hoàn thiện tiếp.

* Đăng ký / Đăng nhập / Đổi mật khẩu / Phân quyền (`NORMAL`, `ADMIN`)
* Mã hóa mật khẩu (`SHA-256` + salt)
* Hồ sơ cá nhân, ví tiền (`balance`), tạm giữ/hoàn tiền nguyên tử & doanh thu
* Admin Panel quản lý người dùng (khóa/mở khóa) và đóng cưỡng bức phiên đấu giá
* Seller Dashboard tạo sản phẩm và mở/đóng phiên đấu giá
* Xem danh sách, lọc theo trạng thái/danh mục & tìm kiếm phiên đấu giá
* Đặt giá thủ công, Auto-Bid, xem lịch sử đặt giá & biểu đồ đường (Line Chart) realtime
* Vòng đời phiên tự động (State Machine) & Anti-Sniping gia hạn phút chót
* Push thông báo realtime tới các Client đang theo dõi phiên
