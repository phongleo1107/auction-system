# TIEN_DO.md – Kế Hoạch & Tiến Độ Tuần 3

---

## Bảng Tổng Quan Tiến Độ

| Thành viên | Mảng phụ trách | Nhiệm vụ chính Tuần 3 | Trạng thái |
| :--- | :--- | :--- | :---: |
| **Nguyễn Văn Toàn** | Domain / OOP | Kiểm tra invariant và trạng thái của Model khi tích hợp | 🟡 Đang làm |
| **Lê Hải Phong** | Logic & Data | Bổ sung kiểm thử nghiệp vụ, dữ liệu và đặt giá đồng thời | 🟡 Đang làm |
| **Vũ Hoàng Anh** | Server & Network | Hoàn thiện PLACE_BID và broadcast realtime qua Socket | 🟡 Đang làm |
| **Nguyễn Đình Tú** | Client GUI | Kết nối GUI với Server và hiển thị dữ liệu thật | 🟡 Đang làm |

*Trạng thái: 🟢 Hoàn thành · 🟡 Đang làm · 🔴 Bị tắc*

---

## Nhiệm Vụ Chi Tiết Tuần 3

### 1. Nguyễn Văn Toàn (Domain / OOP)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/model/` và `src/main/java/com/team/auction/factory/`.
* **Công việc cụ thể:**
  - [ ] Kiểm tra các điều kiện luôn phải đúng của `Auction`: chỉ phiên `RUNNING` mới nhận giá, giá mới phải lớn hơn giá hiện tại và người thắng phải là người trả giá cao nhất.
  - [ ] Đảm bảo mỗi lần đặt giá hợp lệ đều cập nhật `currentPrice`, `currentWinner` và `bidHistory` thống nhất.
  - [ ] Kiểm tra các trạng thái `OPEN`, `RUNNING`, `FINISHED`, `PAID`, `CANCELED` không bị chuyển sai khi tích hợp.
  - [ ] Bổ sung test cho giá không hợp lệ, phiên đã đóng và bidder không hợp lệ.
  - [ ] Hỗ trợ sửa lỗi hồi quy - lỗi làm hỏng chức năng Model đã chạy đúng sau khi thêm code Network hoặc GUI.

* **Trọng tâm khi vấn đáp:** Invariant của phiên đấu giá, đa hình và lý do `Auction.placeBid()` cần `synchronized`.

### 2. Lê Hải Phong (Logic & Data)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/service/`, `dao/`, `exception/` và `src/test/java/com/team/auction/`.
* **Công việc cụ thể:**
  - [ ] Bổ sung test đăng ký User hoặc Auction bị trùng.
  - [ ] Bổ sung test nhiều luồng cùng đặt giá để kiểm tra không mất giao dịch và vẫn giữ đúng giá cao nhất.
  - [ ] Kiểm tra `AuctionManager` xác thực đúng Auction, User và quyền `Bidder` trước khi đặt giá.
  - [ ] Kiểm tra các request có payload thiếu, `null`, sai kiểu hoặc sai số lượng phần tử.
  - [ ] Tích hợp `FileDAO` vào luồng khởi động và dừng Server nếu cần lưu dữ liệu.
  - [ ] Đảm bảo các chức năng Service, Exception và DAO đã hoàn thành không phát sinh lỗi hồi quy sau khi tích hợp Network và GUI.

* **Trọng tâm khi vấn đáp:** Singleton, `ConcurrentHashMap`, xác thực nghiệp vụ, Java Serialization và xử lý đặt giá đồng thời.

### 3. Vũ Hoàng Anh (Server & Network)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/network/` và `src/main/java/com/team/auction/observer/`.
* **Công việc cụ thể:**
  - [ ] Hoàn thiện request `PLACE_BID` từ Client đến `AuctionManager`.
  - [ ] Gọi `notifyObservers()` sau khi đặt giá thành công để gửi giá mới đến các Client đang kết nối.
  - [ ] Bổ sung cơ chế Client nhận broadcast ở luồng riêng, không làm chặn request-response thông thường.
  - [ ] Đảm bảo nhiều luồng ghi vào cùng `ObjectOutputStream` không làm hỏng dữ liệu truyền đi.
  - [ ] Kiểm thử nhiều Client cùng kết nối và cùng đặt giá gần như đồng thời.
  - [ ] Kiểm thử action không hợp lệ, payload sai và Client ngắt kết nối đột ngột.
  - [ ] Đóng `Socket`, `ObjectInputStream` và `ObjectOutputStream` đúng cách sau khi Client kết thúc.

* **Trọng tâm khi vấn đáp:** TCP Socket, ObjectStream, server đa luồng và Observer Pattern.

### 4. Nguyễn Đình Tú (Client GUI)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/gui/` và `src/main/resources/fxml/`.
* **Công việc cụ thể:**
  - [ ] Kết nối `LoginController` với `ServerConnection` để đăng nhập bằng dữ liệu thật thay vì chỉ kiểm tra rỗng.
  - [ ] Hiển thị thông báo đăng nhập thành công hoặc thất bại dựa trên `Response` từ Server.
  - [ ] Gửi request `GET_AUCTIONS` và hiển thị danh sách Auction thật thay cho dữ liệu mẫu.
  - [ ] Gửi request `PLACE_BID` khi người dùng đặt giá và hiển thị lỗi do Server trả về.
  - [ ] Nhận thông báo giá mới từ Server và cập nhật `ListView`.
  - [ ] Đảm bảo cập nhật giao diện trên JavaFX Application Thread để không làm treo giao diện.
  - [ ] Kiểm tra các chức năng validation và điều hướng cũ không bị lỗi hồi quy sau khi tích hợp Socket.

* **Trọng tâm khi vấn đáp:** MVC JavaFX, FXML, `@FXML`, request-response và cập nhật giao diện từ luồng mạng.

---

## Tiêu Chí Hoàn Thành Tuần 3

- [ ] Đăng nhập từ GUI qua Socket thật.
- [ ] GUI hiển thị danh sách Auction lấy từ Server.
- [ ] GUI đặt giá thành công qua Server.
- [ ] Giá hiện tại, người thắng và lịch sử bid được cập nhật đúng.
- [ ] Các Client khác nhận được giá mới sau khi có bid.
- [ ] Request sai không làm `ClientHandler` hoặc Server dừng bất thường.
- [ ] Có test nhiều Client đặt giá đồng thời.
- [ ] Có test broadcast sau khi đặt giá thật.
- [ ] Giao diện không còn dùng dữ liệu mẫu trong luồng chính.
- [ ] `mvn -B test` chạy xanh.
- [ ] Các chức năng hoàn thành từ Tuần 2 không bị lỗi hồi quy sau khi tích hợp.
- [ ] Có thể demo trọn vẹn luồng đăng nhập, xem Auction, đặt giá và nhận cập nhật realtime.

---

## Trọng Tâm Vấn Đáp Chung

- Trình bày luồng **GUI → ServerConnection → Socket → ClientHandler → AuctionManager → Response**.
- Giải thích các điều kiện luôn phải đúng của một phiên đấu giá.
- Giải thích cách `synchronized` ngăn nhiều luồng ghi đè kết quả đặt giá.
- Giải thích cách Server gửi broadcast đến nhiều Client.
- Nắm rõ cách xử lý payload sai và Client ngắt kết nối.
- Không đánh dấu hoàn thành chỉ vì class hoặc interface đã tồn tại; phải có luồng chạy thật hoặc test chứng minh.
