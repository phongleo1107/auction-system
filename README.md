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

## Quy tắc làm việc
- Nhánh: `main` (ổn định), `dev` (tích hợp), `feature/<tên>` (mỗi người một nhánh)
- Commit theo Conventional Commits, commit thường xuyên mỗi ngày
- Mọi thay đổi vào `dev` đi qua Pull Request, cần ít nhất 1 người review
- **Mỗi thành viên phải hiểu và giải thích được toàn bộ code.** Nếu không, cả nhóm bị 0 điểm.

## Phân công

| Thành viên | Mảng phụ trách | Ghi chú |
|---|---|---|
| Nguyễn Văn Toàn | Domain / OOP | Entity, User, Item, ItemFactory |
| Vũ Hoàng Anh | Server & Networking | Server, ClientHandler, protocol, broadcast |
| Nguyễn Đình Tú | Client GUI | FXML, controller, màn hình realtime |
| Lê Hải Phong | Logic, Data & Quality | AuctionManager, exception, Serialization, JUnit, CI |

Mọi người đều review PR của các mảng khác.

## Lộ trình

| Tuần | Mục tiêu |
|---|---|
| 6 | Tạo repo, skeleton, class diagram, JavaFX Hello World |
| 7 | Observer, logic đấu giá, xử lý đồng thời |
| 8 | Custom exception, JUnit, refactor, MVC |
| 9 | Maven, Checkstyle, CI, Socket, Serialization |
| 10 | Server đa luồng, realtime qua socket, GUI chính, coverage ≥ 60% |
| 11–12 | Tích hợp end-to-end, sửa lỗi |
| 13–14 | Hoàn thiện UI, chức năng nâng cao, README, slide |
| 15 | Demo và trình bày |

## Tài liệu
- OpenJFX: https://openjfx.io/openjfx-docs/
- Baeldung Sockets: https://www.baeldung.com/a-guide-to-java-sockets
- Refactoring Guru: https://refactoring.guru/design-patterns
- JUnit 5: https://docs.junit.org/current/user-guide/
- Conventional Commits: https://www.conventionalcommits.org/