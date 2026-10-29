# TIEN_DO.md – Tiến độ & Bài tập Thực hành Tuần

---

## 📌 Bảng Tổng quan Tiến độ
| Thành viên | Mảng phụ trách | Nhiệm vụ chính hiện tại | Trạng thái |
| :--- | :--- | :--- | :---: |
| **Nguyễn Văn Toàn** | Domain / OOP | Hoàn thiện cấu trúc Model, Kế thừa & `ItemFactory` | 🟡 |
| **Lê Hải Phong** | Logic & Data | Cài đặt `AuctionManager`, Exception Custom & `FileDAO` | 🟡 |
| **Vũ Hoàng Anh** | Server & Network | Dựng khung Protocol, Socket Server & Observer Pattern | 🟡 |
| **Nguyễn Đình Tú** | Client GUI | Màn hình Login, Auction List FXML & Validation | 🟡 |

*Ghi chú: 🟢 Hoàn thành · 🟡 Đang thực hiện · 🔴 Bị tắc nghẽn*

---

## Phân Công Nhiệm Vụ

### 1. Nguyễn Văn Toàn (Domain / OOP)
* **Nhiệm vụ:**
  * Tạo class abstract `Entity`, `User`, `Item`.
  * Viết các class con: `Bidder`, `Seller`, `Admin` và `Electronics`, `Art`, `Vehicle`.
  * Tạo class `Auction`, `BidTransaction` và enum `AuctionStatus`.
  * Viết `ItemFactory` tạo đối tượng sản phẩm theo type.
* **Mục tiêu hiểu bản chất:** Giải thích được Đóng gói (Encapsulation), Kế thừa (Inheritance) và Đa hình (Polymorphism) khi được gọi hỏi.

---

### 2. Lê Hải Phong (Logic & Data)
* **Nhiệm vụ:**
  * Tạo các Exception: `InvalidBidException`, `AuctionClosedException`, `AuthenticationException`.
  * Viết `AuctionManager` dạng **Singleton**, chứa `Map<String, User>` và `Map<String, Auction>`.
  * Viết `FileDAO` dùng `ObjectOutputStream`/`ObjectInputStream` để lưu/tải dữ liệu ra tệp.
* **Mục tiêu hiểu bản chất:** Giải thích được tại sao dùng `Map`, tác dụng của `Singleton` và `serialVersionUID`.

---

### 3. Vũ Hoàng Anh (Server & Network)
* **Nhiệm vụ:**
  * Tạo class `Request` và `Response` trong package `network.protocol` (implements `Serializable`).
  * Viết `Server` lắng nghe Socket kết nối từ Client.
  * Định nghĩa interface `Observer` và `Subject` phục vụ broadcast thông báo giá mới.
* **Mục tiêu hiểu bản chất:** Giải thích được cách Socket gửi nhận Object và mô hình Observer Pattern.

---

### 4. Nguyễn Đình Tú (Client GUI)
* **Nhiệm vụ:**
  * Dựng file `login.fxml` và `auction_list.fxml` bằng SceneBuilder.
  * Viết `LoginController` và `AuctionListController` bắt sự kiện click nút.
  * Kiểm tra dữ liệu đầu vào (phải nhập đủ username, giá đặt là số dương).
* **Mục tiêu hiểu bản chất:** Giải thích được luồng hoạt động của JavaFX Controller và kết nối FXML.
