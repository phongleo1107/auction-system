# auction-system

Bài tập lớn Lập trình nâng cao, HK II 2025–2026. Nhóm 4 người.

## Mục tiêu
- Hoàn thành đầy đủ các yêu cầu bắt buộc (10 điểm)
- Làm thêm tối đa 1–2 chức năng nâng cao (+1 điểm): Auto-Bidding, Anti-sniping, Bid History Chart
- Code sạch, có test, chạy được end-to-end: 1 Server + nhiều Client

## Chức năng chính
- **Người dùng:** Bidder, Seller, Admin; đăng ký và đăng nhập
- **Sản phẩm:** thêm, sửa, xóa (Electronics, Art, Vehicle)
- **Đặt giá:** kiểm tra hợp lệ, cập nhật realtime cho mọi client
- **Phiên đấu giá:** OPEN → RUNNING → FINISHED → PAID/CANCELED, tự đóng khi hết giờ
- **Đồng thời:** không lost update, không rollback, không có hai người cùng thắng
- **Lỗi:** custom exception, xử lý lỗi kết nối

## Công nghệ
- Java 17+, Maven, JavaFX + FXML (SceneBuilder)
- Java Socket, Serialization
- Design Patterns: Singleton, Factory Method, Observer
- JUnit 5, Checkstyle, GitHub Actions
- Google Java Style Guide

## Trạng thái hiện tại

Repo skeleton đã được tạo đầy đủ và nhóm đang làm việc trong **tuần 5**.
Các package, class khung, Maven, JUnit, JavaFX entry point, FXML mẫu và CI đã
có sẵn để mọi thành viên bắt đầu phát triển ngay.

Các method chưa triển khai nghiệp vụ vẫn ném
`UnsupportedOperationException("TODO")`; đây là điểm bắt đầu để bổ sung logic
theo nhiệm vụ tuần 5, không phải lỗi cần xử lý đồng loạt ngay lúc này.

## Bắt đầu nhanh

Yêu cầu JDK 17+ và Maven 3.9+.

```bash
mvn -B test
```

Lệnh trên biên dịch project và chạy test mẫu. Để chạy màn hình JavaFX tối thiểu:

```bash
mvn javafx:run
```

Nhánh `dev` là nhánh tích hợp hằng ngày; `main` chỉ chứa phiên bản ổn định.
Mỗi thành viên tạo `feature/<ten-nhiem-vu>`, mở Pull Request vào `dev`, chờ
ít nhất một người review và CI xanh trước khi merge.

## Cấu trúc mã nguồn

Các package đã được tạo theo PRD trong `src/main/java/com/team/auction`:

- `model`, `factory`: entity, role, trạng thái và Factory Method.
- `service`, `exception`, `dao`: điểm nối cho nghiệp vụ, lỗi và Serialization.
- `observer`, `network`: Observer và protocol/socket client-server.
- `gui`: JavaFX entry point, controller và FXML.

Skeleton đã hoàn tất ở mức cấu trúc. Tuần 5 tập trung triển khai collection,
exception, file I/O và API nghiệp vụ cơ bản trên nền cấu trúc này. Logic đấu
giá đầy đủ, socket, đa luồng và giao diện hoàn chỉnh sẽ được phát triển theo
các tuần tiếp theo.

## Quy tắc làm việc
- Nhánh: `main` (ổn định), `dev` (tích hợp), `feature/<tên>` (mỗi người một nhánh)
- Commit theo Conventional Commits, commit thường xuyên mỗi ngày
- Mọi thay đổi vào `dev` đi qua Pull Request, cần ít nhất 1 người review
- **Mỗi thành viên phải hiểu và giải thích được toàn bộ code.** Nếu không, cả nhóm bị 0 điểm.

## Kiến thức hiện tại và phân công tuần 5

Hiện tại nhóm đang ở **tuần 5**. Kiến thức đã học gồm hệ sinh thái Java, OOP,
Java nâng cao, kế thừa/đa hình, lớp trừu tượng, interface, generic, cấu trúc dữ
liệu, xử lý ngoại lệ và luồng vào/ra. Design pattern học ở tuần 6, đa luồng ở
tuần 7, tái cấu trúc và kiểm thử ở tuần 8, tích hợp/triển khai ở tuần 9. Lập
trình mạng và serialization là phần tự học.

| Thành viên | Việc cần làm ngay trong tuần 5 |
|---|---|
| Nguyễn Văn Toàn | Hoàn thiện model `Entity`, `User`, `Item`, `Auction`, `BidTransaction`; kiểm tra kế thừa, đa hình, collection và invariant dữ liệu |
| Vũ Hoàng Anh | Chốt `Request`/`Response`, xử lý exception ở biên, thử I/O cấu hình/cổng; chỉ làm socket spike nhỏ |
| Nguyễn Đình Tú | Dựng login/danh sách auction bằng FXML/controller và validation dữ liệu nhập |
| Lê Hải Phong | Hoàn thiện `AuctionManager` ở mức API, DAO file I/O/serialization tối thiểu, test exception và collection |

Phân công và tiến độ chi tiết được duy trì trong [AGENT.md](AGENT.md) và
[TIEN_DO.md](TIEN_DO.md).

## Phân công tổng quát

| Thành viên | Mảng phụ trách | Ghi chú |
|---|---|---|
| Nguyễn Văn Toàn | Domain / OOP | Entity, User, Item, Auction, BidTransaction |
| Vũ Hoàng Anh | Server foundation | Protocol, I/O và exception ở biên; socket spike tự học |
| Nguyễn Đình Tú | Client GUI | FXML, controller, validation và view model |
| Lê Hải Phong | Logic, Data & Quality | AuctionManager, DAO I/O, exception và test cơ bản |

Mọi người đều review PR của các mảng khác.

## Lộ trình

| Tuần | Mục tiêu |
|---|---|
| 5 **(hiện tại)** | Hoàn thiện chức năng trên skeleton: cấu trúc dữ liệu, exception, I/O và API nghiệp vụ |
| 6 | Mẫu thiết kế: Factory Method, Observer, Singleton; hoàn thiện class diagram |
| 7 | Đa luồng, xử lý đồng thời và bảo vệ dữ liệu đấu giá |
| 8 | Tái cấu trúc mã nguồn, JUnit, kiểm thử hồi quy và MVC |
| 9 | Tích hợp, triển khai, Checkstyle, CI, Socket và Serialization |
| 10 | Server đa luồng, realtime qua socket, GUI chính, coverage ≥ 60% |
| 11–12 | Tích hợp end-to-end, sửa lỗi |
| 13–14 | Hoàn thiện UI, chức năng nâng cao, README, slide |
| 15 | Demo và trình bày |

**Tự học song song:** lập trình mạng và Java Serialization; chỉ tích hợp vào
luồng chính sau khi protocol và API đã được review.

## Tài liệu
- OpenJFX: https://openjfx.io/openjfx-docs/
- Baeldung Sockets: https://www.baeldung.com/a-guide-to-java-sockets
- Refactoring Guru: https://refactoring.guru/design-patterns
- JUnit 5: https://docs.junit.org/current/user-guide/
- Conventional Commits: https://www.conventionalcommits.org/