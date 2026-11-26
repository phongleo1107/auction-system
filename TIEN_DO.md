# TIEN_DO.md – Kế Hoạch & Tiến Độ Tuần 3

---

## Bảng Tổng Quan Tiến Độ

| Thành viên | Mảng phụ trách | Nhiệm vụ chính Tuần 3 | Trạng thái |
| :--- | :--- | :--- | :---: |
| **Nguyễn Văn Toàn** | Domain / OOP | Hoàn thiện invariant và tính nhất quán trạng thái của Model | 🟡 Đang làm |
| **Lê Hải Phong** | Logic & Data | Tích hợp lưu trữ FileDAO, kiểm thử nghiệp vụ và hồi quy Service/DAO | 🟡 Đang làm |
| **Vũ Hoàng Anh** | Server & Network | Hoàn thiện xử lý Request/Response, payload và broadcast realtime | 🟡 Đang làm |
| **Nguyễn Đình Tú** | Client GUI | Kết nối GUI với Server và hiển thị dữ liệu thật | 🔴 Chưa hoàn thành |

*Trạng thái: 🟢 Hoàn thành · 🟡 Đang làm · 🔴 Bị tắc*

---

## Nhiệm Vụ Chi Tiết Tuần 3

### 1. Nguyễn Văn Toàn (Domain / OOP)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/model/` và `src/main/java/com/team/auction/factory/`.
* **Công việc cụ thể:**
  - [x] `Auction.placeBid()` chỉ nhận giá khi trạng thái `RUNNING`, yêu cầu giá mới cao hơn giá hiện tại và cập nhật giá, người thắng cùng lịch sử bid trong thao tác đồng bộ.
  - [ ] Hoàn thiện invariant cho bidder và giá không hợp lệ; bảo đảm `currentPrice`, `currentWinner`, `bidHistory` và vòng đời trạng thái không thể lệch nhau qua các setter.
  - [ ] Phối hợp với Lê Hải Phong để xử lý lỗi Model phát hiện qua kiểm thử nghiệp vụ và hồi quy; quyền sở hữu test thuộc Lê Hải Phong.

* **Trọng tâm khi vấn đáp:** Invariant của phiên đấu giá, vòng đời trạng thái và lý do `Auction.placeBid()` cần `synchronized`.

### 2. Lê Hải Phong (Logic & Data)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/service/`, `dao/`, `exception/` và `src/test/java/com/team/auction/`.
* **Công việc cụ thể:**
  - [x] Bổ sung test đăng ký trùng, xác thực Auction/User/`Bidder` và đặt giá đồng thời giữ giá cao nhất.
  - [ ] Tích hợp `FileDAO` vào khởi động/dừng Server để có luồng lưu và đọc dữ liệu thực tế; hiện `FileDAO` mới có thao tác đọc/ghi độc lập.
  - [ ] Chạy hồi quy các chức năng Service, Exception và DAO sau khi tích hợp Network và GUI; chưa xác nhận `mvn -B test` chạy xanh.

* **Trọng tâm khi vấn đáp:** Singleton, xác thực nghiệp vụ, `ConcurrentHashMap`, Java Serialization và đặt giá đồng thời.

### 3. Vũ Hoàng Anh (Server & Network)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/network/` và `src/main/java/com/team/auction/observer/`.
* **Công việc cụ thể:**
  - [x] Hoàn thiện request `PLACE_BID` từ Client đến `AuctionManager`.
  - [x] Gọi `notifyObservers()` sau khi đặt giá thành công để gửi giá mới đến các Client đang kết nối.
  - [x] Bổ sung cơ chế Client nhận broadcast ở luồng riêng, không làm chặn request-response thông thường.
  - [x] Đảm bảo nhiều luồng ghi vào cùng `ObjectOutputStream` không làm hỏng dữ liệu truyền đi.
  - [x] Kiểm thử nhiều Client cùng kết nối và cùng đặt giá gần như đồng thời.
  - [x] Kiểm thử action không hợp lệ, payload sai và Client ngắt kết nối đột ngột.
  - [x] Đóng `Socket`, `ObjectInputStream` và `ObjectOutputStream` đúng cách sau khi Client kết thúc.
  - [x] Hoàn thiện luồng `Request`/`Response` cho `PLACE_BID`, chuyển payload hợp lệ sang `AuctionManager` và ánh xạ lỗi nghiệp vụ vào `Response`.
  - [x] Kiểm tra payload: action/payload thiếu, `null`, sai kiểu, sai số phần tử và Client ngắt kết nối phải được xử lý không làm Server dừng.
  - [x] Hoàn thiện broadcast sau đặt giá thành công qua Observer và bảo vệ ghi `ObjectOutputStream` khi nhiều luồng gửi đồng thời.
  - [x] Viết test kết nối nhiều Client, đặt giá gần như đồng thời và đóng tài nguyên Socket/ObjectStream đúng cách.

* **Trọng tâm khi vấn đáp:** TCP Socket, ObjectStream, xử lý payload, server đa luồng và broadcast bằng Observer Pattern.

### 4. Nguyễn Đình Tú (Client GUI)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/gui/` và `src/main/resources/fxml/`.
* **Công việc cụ thể:**
  - [ ] Kết nối luồng đăng nhập thực: `LoginController` → `ServerConnection` → `Response`, hiển thị thành công/thất bại; hiện đăng nhập chỉ kiểm tra trường rỗng rồi chuyển màn hình.
  - [ ] Gửi `GET_AUCTIONS` và hiển thị danh sách Auction thật thay cho dữ liệu mẫu; hiện danh sách vẫn là dữ liệu mẫu.
  - [ ] Gửi `PLACE_BID`, hiển thị kết quả/lỗi và nhận broadcast để cập nhật giá trong `ListView`; hiện thao tác đặt giá chỉ hiển thị thông báo cục bộ.
  - [ ] Đảm bảo callback mạng cập nhật UI trên JavaFX Application Thread; chạy lại kiểm tra validation và điều hướng cũ.

* **Trọng tâm khi vấn đáp:** MVC JavaFX, FXML, `@FXML`, request-response và cập nhật giao diện từ luồng mạng.

---

## Tiêu Chí Hoàn Thành Tuần 3

- [ ] Đăng nhập, xem danh sách Auction và đặt giá hoạt động trọn luồng qua Socket thay cho dữ liệu mẫu; GUI hiện chưa kết nối Server.
- [ ] Giá hiện tại, người thắng và lịch sử bid được cập nhật trong Model sau bid hợp lệ; broadcast và cập nhật GUI sau bid chưa được nối hoàn chỉnh.
- [ ] Request/payload sai và Client ngắt kết nối không làm `ClientHandler` hoặc Server dừng bất thường; hiện mới có một số kiểm tra payload cơ bản.
- [ ] Có test đặt giá đồng thời nhiều luồng/Client và kiểm tra không mất giao dịch; hiện đã có test Service nhiều luồng, chưa có test nhiều Client qua Socket.
- [ ] Xác nhận `mvn -B test` chạy xanh, các chức năng Tuần 2 không bị lỗi hồi quy và luồng realtime demo hoạt động.

---

## Trọng Tâm Vấn Đáp Chung

- Trình bày luồng **GUI → ServerConnection → Socket → ClientHandler → AuctionManager → Response**.
- Giải thích các điều kiện luôn phải đúng của một phiên đấu giá.
- Giải thích cách `synchronized` ngăn nhiều luồng ghi đè kết quả đặt giá.
- Giải thích cách Server gửi broadcast đến nhiều Client.
- Nắm rõ cách xử lý payload sai và Client ngắt kết nối.
- Không đánh dấu hoàn thành chỉ vì class hoặc interface đã tồn tại; phải có luồng chạy thật hoặc test chứng minh.
