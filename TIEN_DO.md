# Tiến độ dự án

> Mỗi tuần, mỗi thành viên cập nhật mục của mình **trước buổi họp nhóm**.
> Mỗi lần cập nhật, ghi thêm vào đầu mục "Tuần X", không xóa tuần cũ.

---

## Bảng tổng quan

| Thành viên | Mảng | Tuần này đang làm | Trạng thái |
|---|---|---|---|
| Nguyễn Văn Toàn | Domain / OOP | Model và invariant dữ liệu | 🟡 |
| Vũ Hoàng Anh | Server foundation | Protocol class, I/O và exception biên | 🟡 |
| Nguyễn Đình Tú | Client GUI | FXML/controller khung và validation | 🟡 |
| Lê Hải Phong | Logic, Data & Quality | DAO I/O, API nghiệp vụ và test cơ bản | 🟡 |

Chú thích: 🟢 đúng tiến độ · 🟡 có chậm trễ nhỏ · 🔴 bị chặn, cần hỗ trợ

---

## Tuần 5 (16/10 - 23/10)

### Nguyễn Văn Toàn
- **Đã làm:** Có skeleton model cơ bản.
- **Đang làm:** Hoàn thiện `Entity`, `User`, `Item`, `Auction`, `BidTransaction`; kiểm tra quan hệ kế thừa và invariant dữ liệu.
- **Sẽ làm tuần tới:** Áp dụng Factory Method sau khi học mẫu thiết kế.
- **Khó khăn / cần hỗ trợ:** Cần thống nhất API model với Hải Phong trước khi viết service.
- **Link commit / PR:**

### Vũ Hoàng Anh
- **Đã làm:** Có skeleton network và protocol.
- **Đang làm:** Chốt `Request`/`Response`, xử lý exception ở biên và thử I/O cấu hình/cổng.
- **Sẽ làm tuần tới:** Áp dụng Observer ở mức broadcast sau khi học mẫu thiết kế.
- **Khó khăn / cần hỗ trợ:** Socket và serialization là phần tự học, chỉ làm spike nhỏ trong tuần 5.
- **Link commit / PR:**

### Nguyễn Đình Tú
- **Đã làm:** Có JavaFX entry point, FXML login và controller khung.
- **Đang làm:** Dựng màn hình login/danh sách auction và validation dữ liệu nhập.
- **Sẽ làm tuần tới:** Tách View/Controller rõ hơn và chuẩn bị Observer phía client.
- **Khó khăn / cần hỗ trợ:** Chưa triển khai realtime hoặc đa luồng ở tuần 5.
- **Link commit / PR:**

### Lê Hải Phong
- **Đã làm:** Có Maven, JUnit, CI và skeleton DAO/service.
- **Đang làm:** Viết DAO file I/O/serialization tối thiểu, API `AuctionManager`, test exception và collection.
- **Sẽ làm tuần tới:** Áp dụng Singleton có lý do rõ ràng và bổ sung test cho Factory/Observer.
- **Khó khăn / cần hỗ trợ:** Cần API model ổn định từ Toàn.
- **Link commit / PR:**

### Quyết định chung trong tuần
- Tuần 5 chỉ dùng kiến thức đã học: OOP, abstract/interface, generic, collection, exception và I/O.
- Socket/serialization chỉ làm spike tự học; server đa luồng để sau tuần 7.
- Không mở rộng API công khai nếu chưa có review chéo.

---

## Tuần 6 (kế hoạch)

### Nguyễn Văn Toàn
- **Đã làm:**
- **Đang làm:** Áp dụng Factory Method cho sản phẩm và củng cố model.
- **Sẽ làm tuần tới:** Chuẩn bị xử lý đồng thời sau khi học đa luồng.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/domain-skeleton`.

### Vũ Hoàng Anh
- **Đã làm:**
- **Đang làm:** Áp dụng Observer cho thông báo thay đổi và hoàn thiện protocol.
- **Sẽ làm tuần tới:** Chuẩn bị thiết kế server đa luồng, chưa triển khai race-condition phức tạp.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/network-skeleton`.

### Nguyễn Đình Tú
- **Đã làm:**
- **Đang làm:** Hoàn thiện màn hình danh sách/chi tiết và kết nối Observer phía client.
- **Sẽ làm tuần tới:** Chuẩn bị test UI/API và refactor controller.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/gui-skeleton`.

### Lê Hải Phong
- **Đã làm:**
- **Đang làm:** Áp dụng Singleton/DAO ổn định và viết test cho pattern.
- **Sẽ làm tuần tới:** Chuẩn bị refactor và mở rộng JUnit sau khi học kiểm thử.
- **Khó khăn / cần hỗ trợ:**
- **Link commit / PR:** Sẽ cập nhật sau khi mở PR `feature/logic-quality-skeleton`.

### Quyết định chung trong tuần
- Dùng `dev` làm nhánh tích hợp; `main` chỉ nhận thay đổi đã review và CI xanh.
- Nội dung tuần 6 là kế hoạch, không coi là tiến độ đã hoàn thành.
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
