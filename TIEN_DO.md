# TIEN_DO.md – Kế Hoạch & Tiến Độ Dự Án

---

## Bảng Tổng Quan Tiến Độ
| Thành viên | Mảng phụ trách | Nhiệm vụ chính Tuần 1 | Trạng thái |
| :--- | :--- | :--- | :---: |
| **Nguyễn Văn Toàn** | Domain / OOP | Cấu trúc Model, Kế thừa, Đa hình & `ItemFactory` | 🟡 Đang làm |
| **Lê Hải Phong** | Logic & Data | Nghiệp vụ `AuctionManager`, Exception Custom & `FileDAO` | 🟡 Đang làm |
| **Vũ Hoàng Anh** | Server & Network | Giao thức Socket, Server đa luồng & Broadcast `Observer` | 🟡 Đang làm |
| **Nguyễn Đình Tú** | Client GUI | Giao diện FXML (Login, Auction List) & Controller JavaFX | 🟢 Hoàn thành |

*Trạng thái: 🟢 Hoàn thành · 🟡 Đang làm · 🔴 Bị tắc*

---

## Nhiệm Vụ Chi Tiết Tuần 1

### 1. Nguyễn Văn Toàn (Domain / OOP)
* **Phạm vi mã nguồn:** Package `com.team.auction.model` và `com.team.auction.factory`.
* **Công việc cụ thể:**
  - [ ] Rà soát các lớp abstract `Entity`, `User`, `Item` và đảm bảo tính đóng gói (private/protected, getter/setter).
  - [ ] Hoàn thiện các lớp con: `Bidder`, `Seller`, `Admin` (ghi đè `getRoleName()`) và `Electronics`, `Art`, `Vehicle` (ghi đè `getItemType()`).
  - [ ] Hoàn thiện lớp `Auction`, `BidTransaction` và enum `AuctionStatus`.
  - [ ] Viết phương thức `ItemFactory.createItem()` tạo đúng đối tượng theo loại sản phẩm.
  - [ ] Viết unit test cho kế thừa, đa hình và `ItemFactory`.
* **Trọng tâm khi vấn đáp:** Nắm vững và giải thích 4 tính chất OOP (Đóng gói, Kế thừa, Đa hình, Trừu tượng) cùng cách hoạt động của Factory Method.

---

### 2. Lê Hải Phong (Logic & Data)
* **Phạm vi mã nguồn:** Package `com.team.auction.service`, `com.team.auction.dao`, `com.team.auction.exception`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện 3 ngoại lệ: `InvalidBidException`, `AuctionClosedException`, `AuthenticationException`.
  - [x] Triển khai `AuctionManager` theo mẫu **Singleton**, lưu trữ `users` và `auctions` trong `ConcurrentHashMap`.
  - [x] Cài đặt logic nghiệp vụ: `registerUser()`, `createAuction()`, `placeBid()` (kiểm tra trạng thái phiên và chặn giá thấp hơn).
  - [x] Hoàn thiện `FileDAO` ghi/đọc dữ liệu nhị phân với `ObjectOutputStream` và `ObjectInputStream`.
  - [x] Viết unit test cho logic đặt giá và lưu/đọc file.
* **Trọng tâm khi vấn đáp:** Giải thích được tác dụng của Singleton, lý do dùng Map in-memory, thread-safety cơ bản và ý nghĩa của `serialVersionUID`.

---

### 3. Vũ Hoàng Anh (Server & Network)
* **Phạm vi mã nguồn:** Package `com.team.auction.network`, `com.team.auction.observer`.
* **Công việc cụ thể:**
  - [ ] Chuẩn hóa 2 gói tin giao thức: `Request` và `Response` (implements `Serializable`).
  - [ ] Xây dựng `Server` lắng nghe kết nối qua `ServerSocket`, mở luồng `ClientHandler` cho mỗi client kết nối.
  - [ ] Xây dựng `ServerConnection` phía client để kết nối socket, gửi `Request` và nhận `Response`.
  - [ ] Định nghĩa interface `Observer` và `Subject` để chuẩn bị cho cơ chế broadcast cập nhật giá realtime.
  - [ ] Viết test kiểm tra gửi nhận dữ liệu đơn giản qua giao thức `Request`/`Response`.
* **Trọng tâm khi vấn đáp:** Giải thích cách Socket TCP trao đổi ObjectStream, mô hình Server đa luồng và nguyên lý Observer Pattern.

---

### 4. Nguyễn Đình Tú (Client GUI)
* **Phạm vi mã nguồn:** Package `com.team.auction.gui`, `resources/fxml/`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện giao diện bằng SceneBuilder: `login.fxml` (đăng nhập) và `auction_list.fxml` (danh sách phiên).
  - [x] Viết `LoginController`: bắt sự kiện click nút Đăng nhập, kiểm tra không để trống username/password.
  - [x] Viết `AuctionListController`: bắt sự kiện Đặt giá, kiểm tra số tiền nhập vào phải là số thực dương (> 0).
  - [x] Kết nối điều hướng từ `MainApp` để khởi chạy và nạp đúng file FXML.
* **Trọng tâm khi vấn đáp:** Giải thích mô hình MVC trong JavaFX, cách kết nối FXML với Controller qua `@FXML`, và quy trình validate dữ liệu người dùng.

---

## Danh Sách Nhiệm Vụ Tổng Quan Toàn Dự Án (Thời hạn 4-5 tuần)
- [ ] **Giai đoạn 1 (Tuần 1):** Xây dựng khung kiến trúc, hoàn thiện OOP Model, Exception, Singleton Service và DAO lưu tệp.
- [ ] **Giai đoạn 2:** Kết nối mạng hoàn chỉnh qua Java Socket, xử lý điều phối lệnh Request/Response giữa Client và Server.
- [ ] **Giai đoạn 3:** Hiện thực hóa cơ chế Observer Pattern để Broadcast thông tin giá mới realtime tới toàn bộ Client đang xem.
- [ ] **Giai đoạn 4:** Ghép nối giao diện JavaFX với Socket Client, cập nhật bảng danh sách và biểu đồ phiên đấu giá trực tiếp.
- [ ] **Giai đoạn 5:** Xử lý đồng thời đa luồng (Thread-safe), chống race condition/lost update khi nhiều người cùng đặt giá.
- [ ] **Giai đoạn 6:** Viết bộ kiểm thử tự động toàn diện (JUnit 5), tối ưu mã nguồn, đóng gói ứng dụng và nghiệm thu đồ án.