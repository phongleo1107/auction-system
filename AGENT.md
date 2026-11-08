# AGENT.md – Context & Quy tắc cho Agentic AI

---

## Nguyên tắc Sinh Code
1. **Đơn giản & Nhẹ nhàng:** Ưu tiên code rõ ràng, không dùng thư viện ngoài phức tạp trừ các dependency có trong `pom.xml`.
2. **Khung phương thức:** Các method chưa cài đặt nghiệp vụ phải trả về hoặc ném ngoại lệ:
   ```java
   throw new UnsupportedOperationException("TODO");
   ```
3. **Tiếng Việt trong Comment:** Viết Javadoc và comment bằng tiếng Việt rõ ràng, ngắn gọn.
4. **Bảo vệ API:** Không tự ý thay đổi tên class, package hoặc public method đã thống nhất.
5. **Ưu tiên hướng dẫn:** Trước khi sửa mã nguồn, phải đọc kỹ phạm vi công việc trong `TIEN_DO.md`, giải thích cách implement và đưa đoạn code gợi ý trong hội thoại. Chỉ được sửa file sau khi thành viên yêu cầu rõ ràng.
6. **Giới hạn phạm vi:** Chỉ thay đổi package/file thuộc phần thành viên đang phụ trách theo `TIEN_DO.md`. Nếu cần thay đổi ngoài phạm vi, phải nêu rõ lý do và chờ xác nhận.
7. **Hỗ trợ vấn đáp:** Ưu tiên giải thích thiết kế, luồng xử lý, invariant và các trường hợp kiểm thử để thành viên tự implement và hiểu code trước khi thi vấn đáp.

---

## Cấu trúc Package Chuẩn (`com.team.auction`)
* `model`: Chứa các entity (`User`, `Item`, `Auction`, `BidTransaction`, `AuctionStatus`).
* `factory`: `ItemFactory` khởi tạo đối tượng sản phẩm.
* `exception`: Xử lý ngoại lệ custom (`InvalidBidException`, `AuctionClosedException`...).
* `service`: `AuctionManager` quản lý dữ liệu trong bộ nhớ (Map, List).
* `dao`: `FileDAO` lưu/đọc object bằng Java Serialization (`serialVersionUID`).
* `observer`: `Observer` & `Subject` interface cho cơ chế realtime.
* `network`: `protocol` (Request/Response), `server` (Server, ClientHandler), `client` (ServerConnection).
* `gui`: `controller` JavaFX điều khiển giao diện FXML.
