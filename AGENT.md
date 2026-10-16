# Hướng dẫn làm việc với Agentic AI

## Mục tiêu

Đây là project Java 17+ Maven cho hệ thống đấu giá client-server. Agent phải
giúp viết code nhỏ, dễ review và phù hợp kiến thức hiện tại của nhóm; không
tự mở rộng phạm vi hoặc cài nghiệp vụ khi chưa có yêu cầu.

## Quy tắc tiết kiệm token

- Đọc `README.md`, `PRD.md`, `TIEN_DO.md` trước; chỉ đọc file liên quan trực tiếp
  đến nhiệm vụ.
- Tìm symbol/file bằng `rg` hoặc công cụ tìm kiếm trước khi đọc cả thư mục.
- Không lặp lại nội dung tài liệu đã có; trả lời theo dạng: thay đổi, kiểm tra,
  vấn đề còn lại.
- Chỉ chạy test/build nhỏ nhất bao phủ thay đổi. Ưu tiên `mvn -B test`.
- Không tự cài dependency, đổi kiến trúc, đổi API công khai hoặc tạo file tài liệu
  mới nếu chưa cần.
- Nếu yêu cầu mơ hồ về hành vi, hỏi một câu ngắn trước khi sửa; không đoán các
  quyết định ảnh hưởng API.
- Không sửa file ngoài phạm vi. Giữ thay đổi nhỏ, có thể review và không commit
  secrets.

## Quy trình bắt buộc

1. Xác định yêu cầu và file liên quan.
2. Kiểm tra `git status`; giữ nguyên thay đổi của thành viên khác.
3. Đọc interface/model hiện có trước khi thêm code.
4. Sửa code và test cùng một thay đổi khi có logic.
5. Chạy kiểm tra mục tiêu, ghi rõ nếu môi trường thiếu Maven/JDK.
6. Cập nhật `TIEN_DO.md` nếu nhiệm vụ thay đổi tiến độ.
7. Không commit hoặc push nếu người dùng chưa yêu cầu.

## Ranh giới kiến trúc

- `model`: dữ liệu và hành vi cơ bản, thuộc tính `private`, getter/setter khi
  cần; không phụ thuộc JavaFX hoặc socket.
- `service`: nghiệp vụ đấu giá; controller không chứa nghiệp vụ.
- `network`: request/response và socket; server là nơi duy nhất đọc/ghi dữ liệu.
- `dao`: I/O và serialization; mọi class `Serializable` phải có
  `serialVersionUID`.
- `gui`: FXML/controller và hiển thị; gọi service qua API, không truy cập file
  trực tiếp.
- `test`: JUnit 5, tên test mô tả hành vi và kiểm tra lỗi/biên quan trọng.

## Năng lực và phân công hiện tại — Tuần 5

Nhóm đã học: hệ sinh thái Java, OOP, kế thừa, đa hình, abstract class,
interface, generic, cấu trúc dữ liệu, exception và I/O. Design pattern học ở
tuần 6; đa luồng ở tuần 7; tái cấu trúc và kiểm thử ở tuần 8; tích hợp/triển
khai ở tuần 9. Lập trình mạng và serialization là phần tự học.

| Thành viên | Nhiệm vụ tuần 5 | Không giao chính ở tuần 5 |
|---|---|---|
| Nguyễn Văn Toàn | Hoàn thiện model `Entity`, `User`, `Item`, `Auction`, `BidTransaction`; dùng kế thừa/đa hình, collection và generic nếu cần; thống nhất invariant dữ liệu | Design pattern, đa luồng, socket |
| Vũ Hoàng Anh | Thiết kế dữ liệu request/response dạng class/interface; làm I/O cấu hình/cổng và xử lý exception ở biên server; viết tài liệu spike socket nhỏ | Server đa luồng hoàn chỉnh, broadcast realtime |
| Nguyễn Đình Tú | Dựng FXML/controller khung cho login và danh sách auction; kiểm tra dữ liệu nhập bằng exception; tách model hiển thị khỏi controller | Realtime, concurrency, kiến trúc client hoàn chỉnh |
| Lê Hải Phong | Viết `AuctionManager` ở mức API nghiệp vụ tuần 5; triển khai DAO file I/O/serialization tối thiểu; tạo test collection, exception và đọc/ghi file | Singleton/Observer nâng cao trước tuần 6, CI/coverage lớn |

Mỗi nhiệm vụ cần có một người review chéo. Khi hoàn thành tuần 5, cả nhóm phải
chốt API model và protocol tối thiểu để tuần 6 áp dụng design pattern mà không
phá hợp đồng hiện tại.

## Lộ trình giao việc

- Tuần 5: model, collection, exception, file I/O và API khung.
- Tuần 6: áp dụng Factory/Observer/Singleton có kiểm soát.
- Tuần 7: thread safety, server đa luồng và xử lý race condition.
- Tuần 8: refactor, JUnit và kiểm thử hồi quy.
- Tuần 9: tích hợp, CI/CD và hoàn thiện serialization/socket.

Chi tiết yêu cầu chức năng vẫn nằm trong [PRD.md](PRD.md); hướng dẫn chạy nằm
trong [README.md](README.md); tiến độ và quyết định nhóm nằm trong
[TIEN_DO.md](TIEN_DO.md).
