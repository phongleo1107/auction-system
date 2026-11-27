# TIEN_DO.md – Kế Hoạch Reverse Engineer Demo & Hoàn Thiện BTL

---

## Mục Tiêu Hiện Tại

File `Nhiệm vụ BTL.md` và các ảnh đính kèm là **bản demo tham chiếu đã có đủ luồng màn hình**. Nhóm không bắt đầu thiết kế sản phẩm từ trang trắng. Công việc là:

1. Đọc ảnh và ghi lại mỗi vai trò cần màn hình nào, màn hình đó có thông tin/thao tác gì và đi đến đâu.
2. Tái tạo các màn hình chính bằng JavaFX theo bản demo, nhưng lược bớt chi tiết trang trí và dữ liệu phụ để kịp tiến độ.
3. Nối các thao tác quan trọng với Model, Service và Server hiện có; bổ sung nghiệp vụ còn thiếu.
4. Đảm bảo luồng đấu giá thực sự chạy qua IP giữa các máy, có cập nhật giá realtime.

**Không cần làm:** sao chép giao diện pixel-perfect, dựng biểu đồ doanh thu mở rộng trước luồng đấu giá, hoặc làm màn hình rỗng chỉ để nói rằng đã có đủ trang. Màn hình giữ lại phải thể hiện đúng luồng và dữ liệu của bản demo; nghiệp vụ chưa nối phải được đánh dấu rõ.

### Bản Đồ Hiện Trạng Code

| Khu vực | Hiện đã có | Còn thiếu so với demo |
|---|---|---|
| GUI | `login.fxml`, `auction_list.fxml`, `LoginController`, `AuctionListController` | Đăng ký, layout theo vai trò, hồ sơ, chi tiết/phòng đấu giá, giỏ hàng/lịch sử, màn Seller/Admin. Login và danh sách hiện chưa dùng dữ liệu Server. |
| Model | User theo vai trò, Item theo loại, Auction, BidTransaction | Một số thông tin hồ sơ/trạng thái theo ảnh; kiểm soát đầy đủ các chuyển trạng thái; API đọc lịch sử bid cho UI. |
| Service | AuctionManager quản lý User/Auction và đặt bid | Luồng xác thực/đăng ký đầy đủ; nghiệp vụ tạo sản phẩm/phiên, duyệt, giỏ hàng và các quy tắc còn thiếu. |
| Network | Socket, Request/Response, Server, ClientHandler; có các action cơ bản | Server truy cập được qua IP LAN, kiểm soát danh tính trong phiên, broadcast an toàn, test nhiều client và nối GUI. |
| Lưu trữ | FileDAO đọc/ghi snapshot độc lập | Nối lưu/khôi phục vào vòng đời Server nếu kịp và không làm lệch dữ liệu. |

---

## Phạm Vi Một Tuần

### P0 – Luồng demo bắt buộc

**Đăng nhập → danh sách phiên → chi tiết/phòng đấu giá → đặt giá → Server cập nhật → broadcast → các Client và biểu đồ giá đổi theo.** Server phải cho các máy trong cùng mạng LAN kết nối qua IP. Đăng nhập và đặt giá cần xác thực ở Server, không chỉ kiểm tra trên giao diện.

### P1 – Tái tạo giao diện theo ảnh tham chiếu

- Login/Register.
- Bidder: thông tin tài khoản, danh sách đấu giá, chi tiết/phòng đấu giá, lịch sử đấu giá, giỏ hàng.
- Seller: thông tin tài khoản, danh sách sản phẩm, tạo yêu cầu đăng sản phẩm, lịch sử giao dịch và trang nhận tiền.
- Admin: duyệt người dùng, duyệt sản phẩm/thiết lập phiên, quản lý đấu giá, duyệt thanh toán.

Ưu tiên cấu trúc trang, thành phần và luồng điều hướng giống demo ở mức đơn giản. Có thể dùng bảng/list/form cơ bản, không cần hiệu ứng, ảnh tải lên nhiều file, bộ lọc nâng cao hay biểu đồ doanh thu trong tuần đầu. Các thao tác có UI nhưng chưa có nghiệp vụ phải ghi “chưa tích hợp”, không giả lập kết quả thành công.

### P2 – Chỉ làm sau P0

Gia hạn phiên 1 phút nếu có bid trong 30 giây cuối; quy tắc định dạng email/điện thoại/mật khẩu; trạng thái chờ Admin duyệt tài khoản. Nếu còn thời gian mới làm nghiệp vụ tạo/duyệt sản phẩm và lịch sử đơn giản.

### Để Sau Tuần Này

Thanh toán tiền thật, tích hợp ngân hàng/QR, hoàn tiền, rút tiền thực, phí/đối soát doanh thu, xác minh email/SMS và tự động đấu giá. Có thể giữ màn hình theo mẫu demo, nhưng chưa làm hành động giả nếu backend chưa hỗ trợ.

---

## Bảng Tổng Quan Phân Công

| Thành viên | Mảng phụ trách | Phạm vi file chính | Kết quả trong tuần | Trạng thái |
| :--- | :--- | :--- | :--- | :---: |
| **Lê Hải Phong** | Service, nghiệp vụ, SkeletonTest | `service/`, `exception/`, `SkeletonTest.java` | Bổ sung nghiệp vụ User/Auction còn thiếu và test; phối hợp Toàn về dữ liệu Model; không dành tuần để mở rộng Serialization | 🔴 Chưa bắt đầu |
| **Nguyễn Văn Toàn** | Model, Factory | `model/`, `factory/` | Chốt dữ liệu và quy tắc cho User/Auction/BidTransaction; bảo đảm giá, người dẫn đầu, lịch sử bid và trạng thái luôn khớp; thêm gia hạn phiên nếu kịp | 🔴 Chưa bắt đầu |
| **Vũ Hoàng Anh** | Server, Network, NetworkTest | `network/`, `observer/`, `NetworkTest.java` | Chạy Server qua IP LAN; xác thực request; broadcast bid; bảo đảm nhiều Client và kiểm thử Network | 🔴 Chưa bắt đầu |
| **Nguyễn Đình Tú** | Reverse engineer giao diện & JavaFX | `gui/`, `resources/fxml/` | Lập danh mục màn hình từ ảnh demo; tái tạo bản JavaFX giản lược theo các vai trò; ưu tiên màn hình P0 và điểm nối để tích hợp | 🔴 Chưa bắt đầu |

*Trạng thái: 🟢 Hoàn thành · 🟡 Đang làm · 🔴 Chưa bắt đầu/bị tắc*

---

## Nhiệm Vụ Chi Tiết Theo Thành Viên

### 1. Lê Hải Phong (Service & SkeletonTest)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/service/`, `exception/`, `src/test/java/com/team/auction/SkeletonTest.java`.
* **Công việc cụ thể:**
  - [ ] Đọc nghiệp vụ trong tài liệu và thống nhất với Tú các thao tác trên màn Login/Register, danh sách và phòng đấu giá cần gọi Service.
  - [ ] Hoàn thiện đăng ký và đăng nhập: tài khoản không tồn tại/trùng, mật khẩu sai, lỗi đầu vào; thống nhất dữ liệu tối thiểu cần lưu với Toàn.
  - [ ] Hoàn thiện các thao tác cốt lõi cho danh sách phiên và đặt giá: Auction/User không tồn tại, caller không phải Bidder, giá không hợp lệ, phiên chưa mở/đã đóng.
  - [ ] Xác định phần nghiệp vụ cần có để luồng P0 chạy qua GUI và Server; không triển khai thanh toán giả hoặc mở rộng Serialization ngoài nhu cầu lưu/đọc tối thiểu.
  - [ ] Viết/bổ sung SkeletonTest cho đăng ký, đăng nhập, quyền Bidder, đặt giá hợp lệ/sai và đặt giá đồng thời.
  - [ ] Khi test phát hiện lỗi Model, tạo ca tái hiện và gửi Toàn sửa trong `model/`; không tự sửa file ngoài phạm vi.

* **Trọng tâm khi vấn đáp:** Service điều phối nghiệp vụ thế nào, xác thực và phân quyền ở đâu, đặt giá đồng thời được bảo vệ ra sao.

### 2. Nguyễn Văn Toàn (Model & Factory)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/model/`, `factory/`.
* **Công việc cụ thể:**
  - [ ] Đối chiếu thông tin trên ảnh demo với class hiện có; chốt trường dữ liệu thật sự cần cho User, Item, Auction và BidTransaction.
  - [ ] Bảo đảm sau một bid hợp lệ, giá hiện tại, người đang dẫn đầu, lịch sử đặt giá và trạng thái phiên cùng phản ánh một kết quả.
  - [ ] Rà các setter/trạng thái có thể làm thông tin phiên bị mâu thuẫn; thống nhất thay đổi chữ ký API với Phong trước khi sửa.
  - [ ] Cung cấp cách lấy lịch sử bid để Tú vẽ Bar Chart và Anh broadcast trạng thái Auction mới.
  - [ ] Nếu P0 đã chạy ổn, bổ sung quy tắc: bid trong 30 giây cuối thì thời gian kết thúc tăng thêm 1 phút.
  - [ ] Phối hợp Phong xử lý lỗi Model tìm được qua SkeletonTest; Phong sở hữu test, Toàn sở hữu Model.

* **Trọng tâm khi vấn đáp:** Dữ liệu của User/Auction, quy tắc một bid hợp lệ cập nhật những gì và vì sao các thông tin đó phải khớp nhau.

### 3. Vũ Hoàng Anh (Server, Network & NetworkTest)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/network/`, `observer/`, `src/test/java/com/team/auction/NetworkTest.java`.
* **Công việc cụ thể:**
  - [ ] Cho phép cấu hình IP bind/cổng Server và viết cách chạy để Client ở máy khác trong LAN kết nối được.
  - [ ] Thống nhất với Phong cách Client nhận biết User đã đăng nhập; không tin username gửi lại trong từng request nếu chưa xác thực.
  - [ ] Hoàn thiện Request/Response cho các thao tác P0: `LOGIN`, `GET_AUCTIONS`, `PLACE_BID`; thống nhất hợp đồng dữ liệu với Tú trước khi tích hợp.
  - [ ] Chỉ broadcast sau khi bid thành công; gửi Auction đã cập nhật đến các Client đang theo dõi.
  - [ ] Bảo vệ ghi ObjectStream khi response và broadcast đến đồng thời; đóng Socket/Stream khi Client rời đi.
  - [ ] Bổ sung NetworkTest gồm nhiều Client, bid thành công/thất bại, nhận broadcast và ngắt kết nối.
  - [ ] Nếu có lỗi Service/Model, cung cấp request/test tái hiện và phối hợp owner; không tự sửa file ngoài Network.

* **Trọng tâm khi vấn đáp:** Server bind IP/cổng, mỗi kết nối được xử lý ra sao, xác thực request, và cập nhật realtime cho Client.

### 4. Nguyễn Đình Tú (Reverse Engineer Demo & JavaFX)

* **Phạm vi mã nguồn:** `src/main/java/com/team/auction/gui/`, `src/main/resources/fxml/`.
* **Công việc cụ thể:**
  - [ ] **Bước 1 – Lập sơ đồ màn hình từ ảnh:** ghi tên màn, vai trò, thông tin cần hiển thị, nút/thao tác và màn tiếp theo. Dùng ảnh trong `Nhiệm vụ BTL.md` làm đặc tả; không tự thêm luồng ngoài tài liệu.
  - [ ] **Bước 2 – Giản lược giao diện:** giữ bố cục chung (menu vai trò, vùng nội dung, bảng/form/card), màu sắc và nhãn chính; lược hiệu ứng, lọc nâng cao, upload nhiều ảnh và số liệu phụ.
  - [ ] **Bước 3 – Tái sử dụng màn hình đang có:** sửa Login và Auction List hiện tại thay vì tạo bản trùng; thêm FXML/controller cho các màn cần thiết theo thứ tự P0 rồi P1.
  - [ ] Làm trước Login → danh sách đấu giá → chi tiết → phòng đấu giá, có chỗ thể hiện giá hiện tại, bước giá, thời gian, lịch sử và nút đặt giá.
  - [ ] Thêm JavaFX Bar Chart tại phòng đấu giá; hiển thị các mức giá từ lịch sử bid và cập nhật khi có broadcast.
  - [ ] Tiếp tục với form đăng ký, hồ sơ Bidder, giỏ hàng/lịch sử; sau đó dựng màn Seller/Admin theo ảnh dưới dạng phiên bản đơn giản.
  - [ ] Khi backend chưa hỗ trợ thao tác (duyệt, thanh toán, rút tiền), chỉ dựng UI/trạng thái chờ; không tự tạo kết quả thành công.
  - [ ] Chốt controller method và dữ liệu cần với Anh/Phong; không sửa Service/Network/Model. Đảm bảo callback bất đồng bộ cập nhật UI trên JavaFX Application Thread.

* **Trọng tâm khi vấn đáp:** Cách đọc ảnh thành luồng màn hình, vì sao giản lược phần nào, FXML/controller, và cách hiển thị dữ liệu realtime.

---

## Danh Mục Màn Hình Theo Bản Demo

| Vai trò | Màn hình tham chiếu | Mức ưu tiên tuần này | Dữ liệu/thao tác chính |
|---|---|---:|---|
| Chung | Đăng nhập, đăng ký | P0 | Xác thực; chọn vai trò Bidder/Seller khi đăng ký; báo lỗi rõ ràng |
| Bidder | Thông tin tài khoản | P1 | Tên, email, điện thoại, địa chỉ, trạng thái xác minh |
| Bidder | Danh sách đấu giá, chi tiết, phòng đấu giá | P0 | Sản phẩm, giá, lịch, bước giá; đặt giá; lịch sử giá/Bar Chart; broadcast realtime |
| Bidder | Giỏ hàng, lịch sử đấu giá | P1 | Phiên thắng/chưa thanh toán, đã thanh toán; các bid trước đây |
| Seller | Thông tin, danh sách sản phẩm, tạo sản phẩm | P1 | Form sản phẩm, danh sách và trạng thái duyệt |
| Seller | Lịch sử giao dịch, thanh toán/nhận tiền | P2 | Doanh thu và khoản chờ; tuần này dựng giao diện, chưa làm chuyển tiền thật |
| Admin | Quản lý người dùng, duyệt sản phẩm/tạo phiên | P1 | Danh sách chờ duyệt, xem thông tin, duyệt/từ chối và lý do |
| Admin | Quản lý đấu giá, duyệt thanh toán/rút tiền/hoàn tiền | P2 | Bảng yêu cầu và trạng thái; chỉ xử lý nghiệp vụ nếu P0 đã xong |
| Mở rộng | Báo cáo doanh thu, tự động đấu giá | Sau | Không làm trong lát cắt một tuần |

---

## Quy Tắc Phối Hợp

- Một file có một owner: Phong sở hữu Service/Exception/SkeletonTest; Toàn sở hữu Model/Factory; Anh sở hữu Network/Observer/NetworkTest; Tú sở hữu GUI/FXML.
- Đọc mọi file để hiểu phụ thuộc được phép; chỉ sửa file thuộc owner. Khi cần đổi chéo, gửi yêu cầu cụ thể gồm dữ liệu/API cần, lý do và owner sửa.
- Chốt trước hợp đồng P0: `LOGIN [username,password]`, `GET_AUCTIONS`, `PLACE_BID [auctionId,bidderUsername,amount]`; response là `Response`, broadcast dùng `BROADCAST_UPDATE` mang Auction mới. Định dạng đăng ký/session phải chốt với owner trước khi code.
- Giữ thiết kế đơn giản trong Java 17/JavaFX và dependency đã có trong `pom.xml`.
- Docstrings mới hoặc sửa theo `AGENT.md`: Javadoc tiếng Việt gồm **Mục đích – Lý do – Triển khai**; không thêm comment thừa.

---

## Mốc Công Việc 7 Ngày

### Ngày 1 – Reverse engineer và chốt phạm vi

- [ ] Tú lập danh mục màn hình/điều hướng từ ảnh; nhóm xác nhận bản giản lược nào cần cho demo.
- [ ] Cả nhóm chốt P0/P1/P2, không xếp nghiệp vụ chuyển tiền vào P0.
- [ ] Phong/Toàn chốt trường dữ liệu và API Service–Model cần cho P0.
- [ ] Anh chốt cấu hình IP/cổng và hợp đồng Network; Tú chốt giao diện tích hợp.

### Ngày 2 – Nền móng GUI và Server

- [ ] Tú chỉnh Login hiện tại và tạo sơ đồ điều hướng sau login; không dựng lại từ số 0.
- [ ] Anh khởi động Server qua cấu hình IP/cổng; thử kết nối từ Client khác.
- [ ] Phong hoàn thiện nghiệp vụ đăng nhập/đăng ký ở Service; Toàn chốt User/Auction fields.

### Ngày 3 – Danh sách và chi tiết đấu giá

- [ ] Tú giản lược giao diện danh sách/chi tiết theo ảnh demo và dùng FXML/controller hiện tại làm nền.
- [ ] Phong hoàn thiện lấy danh sách phiên và test nghiệp vụ tương ứng.
- [ ] Anh đưa `GET_AUCTIONS` qua Socket; Toàn đảm bảo Model đủ dữ liệu hiển thị.

### Ngày 4 – Phòng đấu giá và biểu đồ

- [ ] Tú làm phòng đấu giá, form đặt giá, lịch sử hiển thị và Bar Chart.
- [ ] Toàn hoàn thiện lịch sử bid, cập nhật người dẫn đầu và trạng thái sau bid.
- [ ] Phong kiểm tra quy tắc bid và bổ sung SkeletonTest.
- [ ] Anh xử lý `PLACE_BID`, response lỗi/thành công và broadcast nhiều Client.

### Ngày 5 – Tích hợp P0 và giao diện vai trò

- [ ] Chạy luồng Login → danh sách → phòng → bid → broadcast với GUI và ít nhất hai Client.
- [ ] Tú thêm các màn P1 theo ảnh: đăng ký, hồ sơ, giỏ hàng/lịch sử, Seller, Admin; đơn giản hóa thành form/bảng/card.
- [ ] Phong/Toàn/Anh sửa lỗi qua đúng owner; không tạo thao tác backend giả cho màn hình mới.

### Ngày 6 – Nghiệp vụ phụ và hồi quy

- [ ] Nếu P0 ổn: làm gia hạn cuối phiên và/hoặc duyệt sản phẩm/tài khoản tối thiểu theo thời gian còn lại.
- [ ] Hoàn thiện NetworkTest nhiều Client và SkeletonTest nghiệp vụ.
- [ ] Tích hợp lưu/khôi phục tối thiểu nếu không ảnh hưởng bid/network; nếu chưa an toàn, ghi rõ chưa xong.
- [ ] Kiểm tra FXML, callback JavaFX thread và kết nối qua IP LAN.

### Ngày 7 – Đóng gói demo

- [ ] Chạy lại luồng demo từ trạng thái sạch, không dùng danh sách đấu giá hard-code làm kết quả thật.
- [ ] Viết lệnh chạy Server/Client và IP/cổng cần cấu hình.
- [ ] Chốt danh sách màn hình đã dựng, nghiệp vụ đã chạy thật và giới hạn còn lại.
- [ ] Mỗi thành viên chuẩn bị giải thích phần mình làm và luồng kết nối giữa các phần.

---

## Tiêu Chí Hoàn Thành

- [ ] Bản demo tham chiếu đã được chuyển thành danh sách màn hình, luồng điều hướng và phần nào được giản lược.
- [ ] Các màn hình P0 tái tạo theo bố cục/nội dung chính của ảnh, không chỉ là placeholder.
- [ ] Server chạy qua IP LAN; ít nhất hai Client kết nối.
- [ ] Đăng nhập, tải danh sách, đặt giá, kiểm tra bid sai và broadcast chạy end-to-end.
- [ ] Giá, người dẫn đầu, lịch sử bid và Bar Chart thể hiện cùng trạng thái mới.
- [ ] Có test nghiệp vụ và Network cho các luồng lõi; xác nhận kết quả hồi quy.
- [ ] Các màn P1 có trạng thái đúng; thao tác backend chưa có được ghi rõ chưa tích hợp.
- [ ] Có hướng dẫn chạy và kịch bản demo; không đánh dấu hoàn thành chỉ vì FXML/class đã tồn tại.

---

## Trọng Tâm Vấn Đáp Chung

- Giải thích cách nhóm đọc bản demo thành màn hình, dữ liệu và luồng thao tác.
- Phân biệt phần giao diện giản lược với phần nghiệp vụ đã thực sự nối backend.
- Trình bày luồng **JavaFX → ServerConnection → Socket → ClientHandler → AuctionManager → Auction → Response/Broadcast**.
- Giải thích cách một bid hợp lệ cập nhật giá, người dẫn đầu và lịch sử; cách ngăn đặt giá đồng thời ghi đè lẫn nhau.
- Trình bày Server chạy qua IP LAN, Observer broadcast và cách JavaFX cập nhật biểu đồ.
- Nêu rõ các phần thanh toán/duyệt nào mới là giao diện và phần nào đã có xử lý thật.
