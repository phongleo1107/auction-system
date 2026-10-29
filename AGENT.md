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
