# Hướng dẫn Agent cho Online Auction System

## Context nhanh

- Dự án BTL Java 17, Maven, JavaFX, TCP Socket và Java Serialization; package gốc là `com.team.auction`.
- Đọc `Nhiệm vụ BTL.md` để nắm yêu cầu sản phẩm, `PRD.md` để nắm kiến trúc và `TIEN_DO.md` để biết đầu việc/owner hiện tại.
- Code hiện có model đấu giá, `AuctionManager`, giao thức Request/Response, Server/ClientHandler, hai màn hình đăng nhập và danh sách đấu giá. Màn hình hiện còn dữ liệu mẫu; GUI chưa dùng Socket. Network đã có xử lý cơ bản `PING`, `LOGIN`, `GET_AUCTIONS`, `PLACE_BID` và broadcast.
- Xem `pom.xml` trước khi đề xuất thêm thư viện. Không thêm dependency nếu JavaFX/JDK hiện có đáp ứng được.

## Quy tắc làm việc

1. Có thể đọc toàn bộ codebase để hiểu luồng và tìm phụ thuộc.
2. Chỉ sửa file thuộc phạm vi được giao cho thành viên đang yêu cầu. Thành viên sở hữu file là người quyết định thay đổi ở file đó; nếu cần sửa chéo, mô tả phần giao tiếp cần thiết và phối hợp với owner, không tự sửa.
3. Không đổi package, tên class, chữ ký API công khai hoặc định dạng protocol đã thống nhất nếu chưa phối hợp với owner liên quan.
4. Ưu tiên hoàn thiện luồng chạy được, nhỏ và kiểm chứng được; không dựng thêm framework hay tính năng ngoài mục tiêu tuần hiện tại.
5. Không tạo dữ liệu mẫu giả như kết quả nghiệp vụ. Nếu chức năng chưa có backend, ghi rõ trạng thái hoặc tạo giao diện chờ tích hợp.
6. Không thêm comment giải thích rời rạc, comment TODO, hay comment nội tuyến thừa. Chỉ viết docstrings/Javadoc theo mẫu dưới đây; giữ comment hiện hữu chỉ khi cần thiết và đúng.
7. Khi có thay đổi ngoài phạm vi, dừng ở đề xuất giao tiếp cụ thể (API, payload, sự kiện, kiểu dữ liệu) để owner thực hiện hoặc xác nhận.
8. Khi hoàn tất, tóm tắt file đã sửa, quyết định API ảnh hưởng thành viên khác và cách kiểm tra. Chỉ chạy kiểm thử khi được yêu cầu.

## Định dạng docstrings bắt buộc

Mọi class, constructor, method và API công khai mới hoặc được sửa cần Javadoc tiếng Việt gồm đúng ba ý: **Mục đích – Lý do – Triển khai**. Không thêm lời giải thích ngoài ba ý này.

```java
/**
 * Mục đích: [Hành vi hoặc trách nhiệm cụ thể].
 * Lý do: [Nhu cầu nghiệp vụ/kỹ thuật mà hành vi đáp ứng].
 * Triển khai: [Cách thực hiện thực tế trong code].
 */
```

Docstring phải mô tả đúng code đã triển khai, không sao chép mô tả dự kiến chưa thực hiện. Không cần viết comment cho từng dòng hoặc getter/setter đơn giản nếu không thay đổi.

## Bản đồ code

| Khu vực | Nội dung |
|---|---|
| `model/`, `factory/` | Entity, vai trò, sản phẩm, phiên đấu giá và invariant |
| `service/`, `exception/` | Nghiệp vụ trong bộ nhớ và ngoại lệ |
| `dao/` | Snapshot và lưu/đọc dữ liệu |
| `network/protocol/` | Request/Response trao đổi qua ObjectStream |
| `network/server/`, `network/client/`, `observer/` | TCP Server, handler, client, broadcast |
| `gui/controller/`, `resources/fxml/` | JavaFX controllers và giao diện |
| `src/test/java/com/team/auction/` | SkeletonTest nghiệp vụ và NetworkTest |

## Quy ước phối hợp

- Mỗi file có đúng một owner. Thay đổi liên quan owner khác phải gửi đề xuất API/payload trước; hai bên thống nhất rồi owner của file thực hiện.
- Ưu tiên payload tuần này: `LOGIN [username, password]`, `GET_AUCTIONS`, `PLACE_BID [auctionId, bidderUsername, amount]`; broadcast dùng `Response` có message `BROADCAST_UPDATE` và data là phiên đấu giá cập nhật. Nếu đổi payload, đồng bộ Client và Server cùng lúc qua phối hợp.
- Trước khi sửa, xác định mục tiêu nhỏ và các file trong phạm vi. Sau khi sửa, rà lại diff để loại bỏ thay đổi ngoài phạm vi và comment thừa.
