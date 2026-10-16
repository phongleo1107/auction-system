# PRD – Hệ thống Đấu giá trực tuyến

> **Tài liệu này dùng để:** (1) mô tả mục tiêu và yêu cầu của dự án cho cả nhóm, (2) làm đầu vào cho Copilot tạo cấu trúc ban đầu của repo.

- Môn học: Lập trình nâng cao, HK II 2025–2026
- Nhóm: 4 thành viên
- Ngôn ngữ: Java 17+
- Điểm: 10 điểm bắt buộc + tối đa 1 điểm thưởng

---

## 1. Mục tiêu

Xây dựng hệ thống đấu giá trực tuyến theo mô hình **Client–Server**:

- Nhiều người dùng (Bidder, Seller, Admin) đăng nhập và tham gia đấu giá cùng lúc.
- Khi có giá mới, tất cả client đang xem phiên đấu giá được cập nhật ngay lập tức.
- Hệ thống không bị sai dữ liệu khi nhiều người đặt giá đồng thời.
- Mã nguồn có cấu trúc rõ ràng, có kiểm thử tự động và tự build trên GitHub.

**Không làm trong phạm vi này:** thanh toán thật, gửi email, triển khai lên cloud.

---

## 2. Công nghệ và ràng buộc

| Hạng mục | Lựa chọn |
|---|---|
| Ngôn ngữ | Java 17+ |
| Build tool | Maven |
| Giao diện | JavaFX + FXML (SceneBuilder) |
| Mạng | Java Socket, gửi object qua `ObjectOutputStream` |
| Lưu trữ | Serialization / File I/O |
| Kiểm thử | JUnit 5 |
| Chuẩn code | Google Java Style Guide, Checkstyle |
| CI/CD | GitHub Actions (build + test khi push) |
| Git | Nhánh `main`, `dev`, `feature/<tên>`; Conventional Commits |

**Quy định của môn học cần nhớ:**
- Lập trình mạng, JavaFX và lưu trữ dữ liệu là **tự học**, không được dạy trên lớp.
- Commit thường xuyên lên GitHub. Không chấp nhận chỉ có một commit vào cuối kỳ.
- **Mỗi thành viên phải hiểu và giải thích được toàn bộ mã nguồn.** Nếu không, cả nhóm bị 0 điểm.

---

## 3. Yêu cầu chức năng

### 3.1 Bắt buộc

**F1. Quản lý người dùng**
- Đăng ký, đăng nhập tài khoản.
- Có 3 vai trò: `Bidder` (đặt giá), `Seller` (đăng sản phẩm), `Admin` (quản lý hệ thống).

**F2. Quản lý sản phẩm đấu giá**
- Thêm, sửa, xóa sản phẩm.
- Sản phẩm có: tên, mô tả, giá khởi điểm, giá hiện tại cao nhất, thời gian bắt đầu và kết thúc.
- Có 3 loại sản phẩm: `Electronics`, `Art`, `Vehicle`.

**F3. Tham gia đấu giá**
- Người dùng đặt giá, giá phải cao hơn giá hiện tại.
- Kiểm tra tính hợp lệ của giá trước khi nhận.
- Cập nhật người dẫn đầu phiên đấu giá.

**F4. Kết thúc phiên đấu giá**
- Tự động đóng phiên khi hết thời gian.
- Xác định người thắng.
- Chuyển trạng thái theo đúng thứ tự: `OPEN → RUNNING → FINISHED → PAID` hoặc `CANCELED`.

**F5. Xử lý lỗi và ngoại lệ**
- Đặt giá thấp hơn giá hiện tại → `InvalidBidException`.
- Đặt giá khi phiên đã đóng → `AuctionClosedException`.
- Đăng nhập sai hoặc không có quyền → `AuthenticationException`.
- Lỗi kết nối hoặc lỗi dữ liệu phải được bắt và hiển thị thông báo, không làm sập ứng dụng.

**F6. Giao diện (JavaFX)**
- Màn hình đăng nhập và đăng ký.
- Danh sách phiên đấu giá.
- Chi tiết sản phẩm.
- Màn hình đấu giá trực tiếp (cập nhật realtime).
- Màn hình quản lý sản phẩm (dành cho Seller).

**F7. Đồng thời và realtime**
- Nhiều client đặt giá cùng lúc không gây lost update, không rollback giá, không có hai người cùng thắng.
- Khi có bid hợp lệ, server gửi thông báo đến tất cả client đang xem phiên đó.
- Không dùng polling liên tục.

### 3.2 Nâng cao (chọn tối đa 2–3, tổng tối đa +1 điểm)

| Tính năng | Mô tả ngắn |
|---|---|
| Auto-Bidding | Người dùng đặt `maxBid` và `increment`. Hệ thống tự trả giá khi có đối thủ. Dùng `PriorityQueue`, ưu tiên theo thời điểm đăng ký. |
| Anti-sniping | Có bid trong X giây cuối thì gia hạn thêm Y giây. |
| Bid History Chart | Biểu đồ đường giá cao nhất theo thời gian, cập nhật realtime (LineChart JavaFX). |

---

## 4. Thiết kế kiến trúc

### 4.1 Mô hình tổng thể

```
[Client JavaFX]  ⇄  Socket (JSON hoặc object)  ⇄  [Server]  →  [DAO / File]
   (MVC)                                          (Controller → Service → DAO)
```

- Chỉ **Server** được đọc và ghi dữ liệu.
- Client chỉ gửi yêu cầu và hiển thị kết quả.

### 4.2 Cấu trúc package

```
src/main/java/com/team/auction/
├── model/          # Entity, User, Bidder, Seller, Admin, Item, Electronics, Art, Vehicle,
│                   # Auction, BidTransaction, enum AuctionStatus
├── exception/      # InvalidBidException, AuctionClosedException, AuthenticationException
├── factory/        # ItemFactory (Factory Method)
├── service/        # AuctionManager (Singleton), logic đấu giá, xác thực
├── observer/       # Observer, Observable (Observer Pattern)
├── network/
│   ├── protocol/   # Request, Response (implements Serializable)
│   ├── server/     # Server, ClientHandler
│   └── client/     # ServerConnection
├── dao/            # Lưu/đọc dữ liệu (Serialization / File I/O)
└── gui/
    ├── controller/ # Controller JavaFX
    └── MainApp.java

src/main/resources/fxml/   # File .fxml (SceneBuilder)
src/test/java/...          # Test, cấu trúc package giống src/main
```

### 4.3 Design Pattern

| Pattern | Áp dụng ở đâu | Ai làm |
|---|---|---|
| Singleton | `AuctionManager` | Hải Phong |
| Factory Method | `ItemFactory` tạo Electronics / Art / Vehicle | Toàn |
| Observer | Thông báo bid mới cho client | Hoàng Anh (server) + Đình Tú (client) |
| Strategy (tùy chọn) | Các loại bid khác nhau, ví dụ auto-bid | Hải Phong |

---

## 5. Phân công

| Thành viên | Mảng | Phạm vi cụ thể |
|---|---|---|
| **Nguyễn Văn Toàn** | Domain / OOP | Các lớp `model`, enum `AuctionStatus`, `ItemFactory`. Chịu trách nhiệm thiết kế lớp và kế thừa. |
| **Vũ Hoàng Anh** | Server & Networking | `Server`, `ClientHandler`, các class `protocol`, cơ chế broadcast cho Observer. |
| **Nguyễn Đình Tú** | Client GUI | Các file `.fxml`, các controller, các màn hình, kết nối realtime phía client. |
| **Lê Hải Phong** | Logic, Data & Quality | `AuctionManager`, logic đấu giá, các exception, Serialization / File I/O, JUnit, Checkstyle, GitHub Actions. |

**Quy tắc phối hợp:**
- Toàn và Hải Phong phải thống nhất API của `model` trước khi viết logic đấu giá.
- Hoàng Anh và Đình Tú phải thống nhất định dạng `protocol` trước khi viết client và server.
- Mọi người review Pull Request của các mảng khác để hiểu toàn bộ hệ thống.

---

## 6. Yêu cầu cho giai đoạn khởi tạo (Tuần 6)

Mục tiêu của tuần này là tạo **khung (skeleton)** để cả nhóm làm song song được. Chưa cần cài logic.

### 6.1 Copilot cần tạo

- [ ] File `pom.xml`: Java 17, JavaFX, JUnit 5, Checkstyle plugin.
- [ ] File `.github/workflows/ci.yml`: build và chạy test khi push hoặc tạo PR.
- [ ] File `.gitignore` cho Java/Maven/IntelliJ.
- [ ] File `README.md` (lấy nội dung từ mục 1, 2, 5 của PRD này).
- [ ] Toàn bộ package và class trong mục 4.2, mỗi class có **Javadoc bằng tiếng Việt**.
- [ ] Mỗi method chỉ có signature và Javadoc, phần thân là `throw new UnsupportedOperationException("TODO");`.
- [ ] Enum `AuctionStatus` có đủ 5 giá trị: `OPEN`, `RUNNING`, `FINISHED`, `PAID`, `CANCELED`.
- [ ] 3 exception class, mỗi class có Javadoc ghi rõ khi nào được ném.
- [ ] Class `Entity` là abstract, `User` và `Item` là abstract kế thừa `Entity`.
- [ ] Một test rỗng trong `src/test` để CI chạy xanh.

### 6.2 Quy tắc viết code

- Tên class, method, biến viết bằng tiếng Anh. Comment và Javadoc viết bằng tiếng Việt.
- Thuộc tính của model để `private`, truy cập qua getter/setter.
- Không để logic nghiệp vụ trong controller của JavaFX.
- Không để Serializable trên class chưa có `serialVersionUID`.

---

## 7. Quy ước làm việc

**Nhánh:**
- `main`: chỉ merge khi CI xanh và đã được review.
- `dev`: nhánh tích hợp hằng ngày.
- `feature/<tên-ngắn>`: mỗi nhiệm vụ một nhánh, ví dụ `feature/item-factory`.

**Commit (Conventional Commits):**
- `feat:` thêm tính năng
- `fix:` sửa lỗi
- `test:` thêm hoặc sửa test
- `refactor:` cải thiện cấu trúc, không đổi hành vi
- `docs:` chỉnh tài liệu

**Pull Request:**
- Mọi thay đổi vào `dev` phải qua PR.
- Cần ít nhất 1 người khác approve.
- CI phải xanh trước khi merge.

**Cập nhật tiến độ:** mỗi tuần, mỗi người cập nhật file `TIEN_DO.md`.

---

## 8. Tiêu chí hoàn thành (Definition of Done)

Một nhiệm vụ được coi là xong khi:
- [ ] Code chạy được và đã merge vào `dev` qua PR.
- [ ] Có test cho phần logic quan trọng (nếu có).
- [ ] CI xanh.
- [ ] Người viết giải thích được code cho một thành viên khác.

---

## 9. Lộ trình

| Tuần | Mục tiêu chính |
|---|---|
| 6 | Tạo repo, skeleton, class diagram, JavaFX Hello World |
| 7 | Observer, logic đấu giá, xử lý đồng thời |
| 8 | Custom exception, JUnit, refactor, MVC |
| 9 | Maven, Checkstyle, CI, Socket, Serialization |
| 10 | Server đa luồng, realtime qua socket, GUI chính, coverage ≥ 60% |
| 11–12 | Tích hợp end-to-end, sửa lỗi |
| 13–14 | Hoàn thiện UI, chức năng nâng cao, README, slide |
| 15 | Demo và trình bày |

---

## 10. Tài liệu tham khảo

- OpenJFX: https://openjfx.io/openjfx-docs/
- Baeldung Java Sockets: https://www.baeldung.com/a-guide-to-java-sockets
- Refactoring Guru (Design Patterns): https://refactoring.guru/design-patterns
- JUnit 5 User Guide: https://docs.junit.org/current/user-guide/
- Google Java Style Guide: https://google.github.io/styleguide/javaguide.html
- Conventional Commits: https://www.conventionalcommits.org/
- GitHub Actions: https://docs.github.com/actions