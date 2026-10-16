# Tiến độ dự án

> Mỗi tuần, mỗi thành viên cập nhật mục của mình **trước buổi họp nhóm**.
> Mỗi lần cập nhật, ghi thêm vào đầu mục "Tuần X", không xóa tuần cũ.

---

## Bảng tổng quan

| Thành viên | Mảng | Tuần này đang làm | Trạng thái |
|---|---|---|---|
| Nguyễn Văn Toàn | Domain / OOP | | 🟡 |
| Vũ Hoàng Anh | Server & Networking | | 🟡 |
| Nguyễn Đình Tú | Client GUI | | 🟡 |
| Lê Hải Phong | Logic, Data & Quality | | 🟡 |

Chú thích: 🟢 đúng tiến độ · 🟡 có chậm trễ nhỏ · 🔴 bị chặn, cần hỗ trợ

---

## Tuần 6 (ngày 16/10 đến 23/10)

### Nguyễn Văn Toàn
- **Đã làm:**
- **Đang làm:** Chốt mô hình `Entity`, `User`, `Item`, các role và `AuctionStatus`; tạo skeleton các model và `ItemFactory`.
- **Sẽ làm tuần tới:** Hoàn thiện thuộc tính/domain API của `Item`, `Auction`, `BidTransaction`; bổ sung test cho Factory Method và thống nhất API với Hải Phong.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/domain-skeleton`.

### Vũ Hoàng Anh
- **Đã làm:**
- **Đang làm:** Chuẩn bị khung `Server`, `ClientHandler`, `Request`, `Response` và interface Observer cho luồng broadcast.
- **Sẽ làm tuần tới:** Chốt protocol request/response với Đình Tú; cài server socket đa luồng tối thiểu và test kết nối.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/network-skeleton`.

### Nguyễn Đình Tú
- **Đã làm:**
- **Đang làm:** Tạo entry point JavaFX, FXML đăng nhập và controller khung để kiểm tra môi trường JavaFX.
- **Sẽ làm tuần tới:** Dựng các màn hình danh sách/chi tiết phiên đấu giá; thống nhất protocol và callback realtime với Hoàng Anh.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/gui-skeleton`.

### Lê Hải Phong
- **Đã làm:**
- **Đang làm:** Tạo Maven build, JUnit 5, Checkstyle plugin, GitHub Actions, DAO Serialization và `AuctionManager` Singleton.
- **Sẽ làm tuần tới:** Chốt API nghiệp vụ với Toàn; cài kiểm tra bid/trạng thái, exception và test đơn vị đầu tiên.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/logic-quality-skeleton`.

### Quyết định chung trong tuần
- Dùng `dev` làm nhánh tích hợp; `main` chỉ nhận thay đổi đã review và CI xanh.
- Mỗi thành viên phát triển trên `feature/<ten-nhiem-vu>` và mở PR vào `dev`.
- Skeleton tuần 6 chỉ cung cấp API và điểm nối; logic nghiệp vụ sẽ được cài từ tuần 7.

---

## Checklist tổng thể

- [x] Repo đã tạo, có nhánh `main` và `dev`
- [x] `pom.xml` build được
- [x] CI chạy xanh
- [x] Skeleton package và class đã merge vào `dev`
- [ ] Logic đấu giá có test
- [ ] Socket client–server chạy được
- [ ] Giao diện chính đã nối với logic
- [ ] Realtime update hoạt động với 2 client trở lên
- [ ] Serialization lưu và tải được dữ liệu
- [ ] Chạy end-to-end: 1 server + nhiều client
- [ ] README đầy đủ hướng dẫn cài đặt và chạy
- [ ] Mọi thành viên giải thích được toàn bộ code