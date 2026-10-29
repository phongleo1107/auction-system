#!/usr/bin/env python3
"""
Tự động sinh tài liệu bài tập PDF theo phong cách chuẩn của môn học (tương đồng Week_6.pdf).
Sử dụng thư viện ReportLab với font DejaVuSans.
"""

import os
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.platypus import SimpleDocTemplate, Paragraph, PageBreak, Preformatted
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont

font_dir = '/home/leon/Documents/College Material/Year 2/1st Semester/Probability and Statistics (UET.MAT1052)/Lab/.venv/lib/python3.14/site-packages/matplotlib/mpl-data/fonts/ttf'
pdfmetrics.registerFont(TTFont('DejaVuSans', f'{font_dir}/DejaVuSans.ttf'))
pdfmetrics.registerFont(TTFont('DejaVuSans-Bold', f'{font_dir}/DejaVuSans-Bold.ttf'))
pdfmetrics.registerFont(TTFont('DejaVuSans-Oblique', f'{font_dir}/DejaVuSans-Oblique.ttf'))
pdfmetrics.registerFont(TTFont('DejaVuSansMono', f'{font_dir}/DejaVuSansMono.ttf'))
pdfmetrics.registerFont(TTFont('DejaVuSansMono-Bold', f'{font_dir}/DejaVuSansMono-Bold.ttf'))

pdf_path = os.path.abspath('Week_1.pdf')

doc = SimpleDocTemplate(
    pdf_path,
    pagesize=A4,
    leftMargin=56,
    rightMargin=56,
    topMargin=42,
    bottomMargin=36
)

# Kiểu dáng tương đồng Week_6.pdf
title_style = ParagraphStyle(
    'DocTitle',
    fontName='DejaVuSans-Bold',
    fontSize=18,
    leading=22,
    textColor=colors.HexColor('#1a1a2e'),
    alignment=1, # Center
    spaceAfter=4
)

subtitle_style = ParagraphStyle(
    'DocSubTitle',
    fontName='DejaVuSans',
    fontSize=11,
    leading=15,
    textColor=colors.HexColor('#16213e'),
    alignment=1, # Center
    spaceAfter=14
)

part_style = ParagraphStyle(
    'PartTitle',
    fontName='DejaVuSans-Bold',
    fontSize=14,
    leading=18,
    textColor=colors.HexColor('#16213e'),
    spaceBefore=11,
    spaceAfter=4
)

ex_title_style = ParagraphStyle(
    'ExTitle',
    fontName='DejaVuSans-Bold',
    fontSize=12,
    leading=16,
    textColor=colors.HexColor('#1a1a2e'),
    spaceBefore=7,
    spaceAfter=2,
    keepWithNext=True
)

desc_style = ParagraphStyle(
    'DescText',
    fontName='DejaVuSans',
    fontSize=10,
    leading=14,
    textColor=colors.HexColor('#000000'),
    leftIndent=12,
    spaceAfter=2,
    keepWithNext=True
)

req_label_style = ParagraphStyle(
    'ReqLabel',
    fontName='DejaVuSans-Bold',
    fontSize=10,
    leading=14,
    textColor=colors.HexColor('#000000'),
    spaceBefore=2,
    spaceAfter=1,
    keepWithNext=True
)

item_style = ParagraphStyle(
    'ItemText',
    fontName='DejaVuSans',
    fontSize=10,
    leading=14,
    textColor=colors.HexColor('#000000'),
    leftIndent=12,
    spaceAfter=1.5
)

code_style = ParagraphStyle(
    'CodeText',
    fontName='DejaVuSansMono',
    fontSize=8.5,
    leading=11.5,
    textColor=colors.HexColor('#000000'),
    leftIndent=14,
    spaceBefore=2,
    spaceAfter=3
)

def add_footer(canvas, doc):
    canvas.saveState()
    canvas.setFont('DejaVuSans', 9)
    canvas.setFillColor(colors.HexColor('#666666'))
    canvas.drawRightString(A4[0] - 56, 26, f'Trang {doc.page}')
    canvas.restoreState()

story = []

# Tiêu đề chính
story.append(Paragraph('Hệ thống Đấu giá Trực tuyến – Bài tập Tuần 1', title_style))
story.append(Paragraph('Khởi tạo Khung Kiến trúc & Nghiệp vụ Cốt lõi · <b>Hạn nộp: 05/11</b>', subtitle_style))

# ==================== PHẦN 1 ====================
story.append(Paragraph('Phần 1: Nguyễn Văn Toàn (Domain & Mô hình OOP)', part_style))

# Bài 1
story.append(Paragraph('Bài 1: Lớp cơ sở Entity và phân cấp Người dùng (User, Bidder, Seller, Admin)', ex_title_style))
story.append(Paragraph('Xây dựng lớp trừu tượng Entity và các lớp người dùng phân quyền trong package model.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp abstract Entity (implements Serializable) gồm thuộc tính id (String) và createdAt (LocalDateTime).', item_style))
story.append(Paragraph('Tạo lớp abstract User kế thừa Entity, bổ sung: username, password, fullName (String).', item_style))
story.append(Paragraph('Định nghĩa phương thức trừu tượng public abstract String getRoleName() trong User.', item_style))
story.append(Paragraph('Tạo 3 lớp con Bidder, Seller, Admin kế thừa User, ghi đè getRoleName() trả về lần lượt "BIDDER", "SELLER", "ADMIN".', item_style))
story.append(Paragraph('Viết main tạo 3 đối tượng trên, lưu vào mảng User[] và in ra roleName để kiểm tra tính đa hình.', item_style))

# Bài 2
story.append(Paragraph('Bài 2: Cây phân cấp Sản phẩm đấu giá (Item, Electronics, Art, Vehicle)', ex_title_style))
story.append(Paragraph('Xây dựng mô hình các loại sản phẩm được đưa lên sàn đấu giá.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp abstract Item kế thừa Entity gồm: name, description (String), startingPrice (double).', item_style))
story.append(Paragraph('Định nghĩa phương thức trừu tượng public abstract String getItemType() trong Item.', item_style))
story.append(Paragraph('Tạo lớp Electronics kế thừa Item, bổ sung: brand (String), warrantyMonths (int), trả về "ELECTRONICS".', item_style))
story.append(Paragraph('Tạo lớp Art kế thừa Item, bổ sung: artist (String), creationYear (int), trả về "ART".', item_style))
story.append(Paragraph('Tạo lớp Vehicle kế thừa Item, bổ sung: brand (String), manufactureYear (int), trả về "VEHICLE".', item_style))
story.append(Paragraph('Đảm bảo đóng gói dữ liệu: các thuộc tính để protected/private và có getter/setter hợp lệ.', item_style))

# Bài 3
story.append(Paragraph('Bài 3: Khởi tạo sản phẩm với Factory Method (ItemFactory)', ex_title_style))
story.append(Paragraph('Áp dụng Factory Pattern trong package factory để tách rời việc khởi tạo đối tượng sản phẩm.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp ItemFactory cung cấp phương thức:', item_style))
code_factory = """public Item createItem(String type, String id, String name, String desc, double price)"""
story.append(Preformatted(code_factory, code_style))
story.append(Paragraph('Dùng switch-case kiểm tra type (không phân biệt hoa thường) để khởi tạo đúng Electronics, Art hoặc Vehicle.', item_style))
story.append(Paragraph('Ném IllegalArgumentException nếu type không thuộc 3 loại trên hoặc để null.', item_style))
story.append(Paragraph('Viết main gọi ItemFactory tạo thử 3 sản phẩm và in ra thông tin kèm getItemType() để kiểm tra.', item_style))

# Bài 4
story.append(Paragraph('Bài 4: Giao dịch đặt giá (BidTransaction) và Trạng thái phiên (AuctionStatus)', ex_title_style))
story.append(Paragraph('Đóng gói thông tin mỗi lượt trả giá và các trạng thái trong vòng đời phiên đấu giá.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo enum AuctionStatus gồm 5 trạng thái: OPEN, RUNNING, FINISHED, PAID, CANCELED.', item_style))
story.append(Paragraph('Tạo lớp BidTransaction (implements Serializable) gồm: id, auctionId, bidderId (String), amount (double), timestamp (LocalDateTime).', item_style))
story.append(Paragraph('Cung cấp constructor đầy đủ tham số và các phương thức getter/setter.', item_style))
story.append(Paragraph('Viết main tạo thử một đối tượng BidTransaction với timestamp là thời điểm hiện tại và in ra số tiền đặt giá.', item_style))

# Bài 5
story.append(Paragraph('Bài 5: Quản lý phiên đấu giá và logic đặt giá (Auction)', ex_title_style))
story.append(Paragraph('Xây dựng lớp Auction quản lý phiên đấu giá và kiểm soát giá đặt mới.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Lớp Auction kế thừa Entity, gồm: item (Item), seller (Seller), currentPrice (double), currentWinner (Bidder), endTime (LocalDateTime), status (AuctionStatus), bidHistory (List<BidTransaction>).', item_style))
story.append(Paragraph('Giá currentPrice ban đầu được gán bằng startingPrice của Item, status ban đầu là OPEN.', item_style))
story.append(Paragraph('Cài đặt phương thức đặt giá synchronized:', item_style))
code_auction = """public synchronized void placeBid(Bidder bidder, double amount)
    throws InvalidBidException, AuctionClosedException"""
story.append(Preformatted(code_auction, code_style))
story.append(Paragraph('Ném AuctionClosedException nếu status khác RUNNING.', item_style))
story.append(Paragraph('Ném InvalidBidException nếu amount <= currentPrice.', item_style))
story.append(Paragraph('Nếu hợp lệ: cập nhật currentPrice = amount, currentWinner = bidder và thêm một BidTransaction vào bidHistory.', item_style))

# ==================== PHẦN 2 ====================
story.append(Paragraph('Phần 2: Lê Hải Phong (Logic Nghiệp vụ & Lưu trữ Dữ liệu)', part_style))

# Bài 1
story.append(Paragraph('Bài 1: Xây dựng hệ thống ngoại lệ tùy biến (Custom Exception)', ex_title_style))
story.append(Paragraph('Tạo các ngoại lệ nghiệp vụ riêng trong package exception phục vụ kiểm soát lỗi hệ thống.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp InvalidBidException kế thừa Exception, ném ra khi giá đặt không hợp lệ (<= giá hiện tại).', item_style))
story.append(Paragraph('Tạo lớp AuctionClosedException kế thừa Exception, ném ra khi đặt giá vào phiên đã kết thúc/chưa mở.', item_style))
story.append(Paragraph('Tạo lớp AuthenticationException kế thừa Exception, ném ra khi xác thực thất bại hoặc người dùng sai quyền.', item_style))
story.append(Paragraph('Tất cả các exception đều có serialVersionUID = 1L và constructor nhận thông điệp lỗi message truyền vào super(message).', item_style))

# Bài 2
story.append(Paragraph('Bài 2: Triển khai AuctionManager theo Singleton Pattern', ex_title_style))
story.append(Paragraph('Xây dựng lớp quản lý trung tâm toàn bộ dữ liệu hệ thống trên bộ nhớ Server.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp AuctionManager trong package service.', item_style))
story.append(Paragraph('Constructor phải có phạm vi private để ngăn việc tạo instance bằng toán tử new từ bên ngoài.', item_style))
story.append(Paragraph('Khai báo thuộc tính: private static AuctionManager instance.', item_style))
story.append(Paragraph('Cung cấp phương thức public static synchronized AuctionManager getInstance() theo kiểu khởi tạo lười (lazy).', item_style))
story.append(Paragraph('Khai báo 2 bảng băm an toàn đa luồng: Map<String, User> users và Map<String, Auction> auctions (dùng ConcurrentHashMap).', item_style))

# Bài 3
story.append(Paragraph('Bài 3: Quản lý người dùng và tạo phiên đấu giá trong AuctionManager', ex_title_style))
story.append(Paragraph('Bổ sung các phương thức quản lý tài khoản và phiên đấu giá vào AuctionManager.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Cài đặt registerUser(User user): kiểm tra thông tin và lưu user vào users map với key là username.', item_style))
story.append(Paragraph('Cài đặt findUserByUsername(String username): tìm và trả về đối tượng User tương ứng.', item_style))
story.append(Paragraph('Cài đặt createAuction(Auction auction): lưu auction vào auctions map với key là id của phiên.', item_style))
story.append(Paragraph('Cài đặt getAuction(String auctionId) và getAllAuctions() trả về danh sách toàn bộ các phiên.', item_style))

# Bài 4
story.append(Paragraph('Bài 4: Điều phối xử lý đặt giá an toàn luồng (placeBid)', ex_title_style))
story.append(Paragraph('Cài đặt phương thức điều phối giao dịch đấu giá cốt lõi tại tầng Service.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Khai báo phương thức trong AuctionManager:', item_style))
code_svc_bid = """public synchronized void placeBid(String auctionId, String bidderId, double amount)
    throws InvalidBidException, AuctionClosedException, AuthenticationException"""
story.append(Preformatted(code_svc_bid, code_style))
story.append(Paragraph('Kiểm tra auctionId tồn tại trong auctions map, nếu không ném IllegalArgumentException.', item_style))
story.append(Paragraph('Tìm người dùng theo bidderId; nếu người dùng không phải instance của Bidder thì ném AuthenticationException.', item_style))
story.append(Paragraph('Gọi auction.placeBid(bidder, amount) để thực hiện giao dịch an toàn đa luồng.', item_style))

# Bài 5
story.append(Paragraph('Bài 5: Đọc và ghi dữ liệu ra tệp bằng Java Serialization (FileDAO)', ex_title_style))
story.append(Paragraph('Xây dựng lớp FileDAO trong package dao phục vụ sao lưu và nạp lại trạng thái hệ thống.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp FileDAO cung cấp hai phương thức:', item_style))
code_dao = """public void save(String filePath, Object data) throws IOException
public Object load(String filePath) throws IOException, ClassNotFoundException"""
story.append(Preformatted(code_dao, code_style))
story.append(Paragraph('Phương thức save dùng ObjectOutputStream bọc FileOutputStream để ghi đối tượng xuống đĩa.', item_style))
story.append(Paragraph('Phương thức load dùng ObjectInputStream bọc FileInputStream để đọc và trả về đối tượng.', item_style))
story.append(Paragraph('Viết main ghi thử một đối tượng User ra tệp temp.dat, sau đó nạp lại và in họ tên để xác nhận dữ liệu trùng khớp.', item_style))

# ==================== PHẦN 3 ====================
story.append(Paragraph('Phần 3: Vũ Hoàng Anh (Giao thức Mạng & Socket Server)', part_style))

# Bài 1
story.append(Paragraph('Bài 1: Thiết kế gói tin giao thức truyền tải (Request & Response)', ex_title_style))
story.append(Paragraph('Chuẩn hóa cấu trúc gói tin trao đổi giữa Client và Server qua ObjectStream.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp Request (implements Serializable) trong network.protocol gồm: action (String), payload (Object).', item_style))
story.append(Paragraph('Tạo lớp Response (implements Serializable) trong network.protocol gồm: success (boolean), message (String), data (Object).', item_style))
story.append(Paragraph('Cả hai lớp đều có serialVersionUID = 1L, constructor đầy đủ và các getter/setter.', item_style))
story.append(Paragraph('Viết main tạo thử một Request("LOGIN", credentials) và Response(true, "Thành công", user) để kiểm tra đóng gói.', item_style))

# Bài 2
story.append(Paragraph('Bài 2: Khởi chạy Socket Server lắng nghe kết nối (Server)', ex_title_style))
story.append(Paragraph('Xây dựng lớp máy chủ mở cổng TCP tiếp nhận các kết nối mạng.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp Server trong network.server gồm các thuộc tính: port (int), running (boolean), serverSocket (ServerSocket), clients (List<ClientHandler>).', item_style))
story.append(Paragraph('Phương thức start(int port): mở ServerSocket tại cổng port, lặp lắng nghe accept() và tạo ClientHandler phục vụ mỗi client.', item_style))
story.append(Paragraph('Phương thức stop(): gán running = false và đóng serverSocket an toàn.', item_style))
story.append(Paragraph('Cung cấp phương thức removeClient(ClientHandler ch) để dọn dẹp khi có client ngắt kết nối.', item_style))

# Bài 3
story.append(Paragraph('Bài 3: Xử lý Client đa luồng với Runnable (ClientHandler)', ex_title_style))
story.append(Paragraph('Xây dựng lớp quản lý phiên giao tiếp 1-1 với một client cụ thể trên một luồng riêng biệt.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp ClientHandler implements Runnable, Observer.', item_style))
story.append(Paragraph('Nhận Socket từ Server, mở ObjectOutputStream (gọi flush()) và ObjectInputStream.', item_style))
story.append(Paragraph('Phương thức run(): chạy vòng lặp đọc Request từ socket, gọi handleRequest(request) và gửi trả Response.', item_style))
story.append(Paragraph('Phương thức sendResponse(Response res): ghi đối tượng Response vào stream và flush.', item_style))
story.append(Paragraph('Đóng stream, đóng socket và gọi server.removeClient(this) khi kết nối kết thúc.', item_style))

# Bài 4
story.append(Paragraph('Bài 4: Thiết lập kết nối Socket phía Client (ServerConnection)', ex_title_style))
story.append(Paragraph('Cung cấp giao diện mạng đơn giản cho ứng dụng Client giao tiếp với Server.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp ServerConnection trong package network.client.', item_style))
story.append(Paragraph('Phương thức connect(String host, int port): khởi tạo Socket kết nối tới Server và mở luồng I/O.', item_style))
story.append(Paragraph('Phương thức sendRequest(Request request): gửi gói tin Request lên Server, chờ đọc và trả về Response nhận được.', item_style))
story.append(Paragraph('Phương thức isConnected() kiểm tra socket còn mở không; disconnect() đóng socket an toàn.', item_style))

# Bài 5
story.append(Paragraph('Bài 5: Áp dụng Observer Pattern cho cơ chế Broadcast Realtime', ex_title_style))
story.append(Paragraph('Định nghĩa các giao diện quan sát để sẵn sàng phát thông báo biến động giá tức thời.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo interface Observer trong package observer với phương thức void update(Object event).', item_style))
story.append(Paragraph('Tạo interface Subject trong package observer gồm:', item_style))
code_subject = """void addObserver(Observer observer);
void removeObserver(Observer observer);
void notifyObservers(Object event);"""
story.append(Preformatted(code_subject, code_style))
story.append(Paragraph('Trong ClientHandler: cài đặt update(Object event) để tự động gửi gói tin Response broadcast biến động giá về cho client tương ứng.', item_style))

# ==================== PHẦN 4 ====================
story.append(Paragraph('Phần 4: Nguyễn Đình Tú (Giao diện JavaFX Client)', part_style))

# Bài 1
story.append(Paragraph('Bài 1: Thiết kế giao diện Đăng nhập (login.fxml)', ex_title_style))
story.append(Paragraph('Dựng màn hình đăng nhập người dùng bằng JavaFX FXML.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo tệp login.fxml trong thư mục resources/fxml/.', item_style))
story.append(Paragraph('Sử dụng layout VBox làm gốc, căn giữa (alignment="CENTER") với khoảng đệm phù hợp.', item_style))
story.append(Paragraph('Gồm các thành phần: Tiêu đề Label, ô nhập TextField (fx:id="usernameField"), PasswordField (fx:id="passwordField"), Label hiển thị lỗi (fx:id="messageLabel"), và Button "Đăng nhập".', item_style))
story.append(Paragraph('Gán liên kết controller: fx:controller="com.team.auction.gui.controller.LoginController" và sự kiện onAction="#handleLogin".', item_style))

# Bài 2
story.append(Paragraph('Bài 2: Cài đặt LoginController và kiểm tra form đăng nhập', ex_title_style))
story.append(Paragraph('Xử lý sự kiện đăng nhập và kiểm tra tính hợp lệ của dữ liệu đầu vào.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp LoginController trong gui.controller với các biến gắn chú thích @FXML khớp với login.fxml.', item_style))
story.append(Paragraph('Cài đặt phương thức @FXML public void handleLogin():', item_style))
story.append(Paragraph('Lấy giá trị từ usernameField và passwordField, cắt bỏ khoảng trắng đầu cuối (trim).', item_style))
story.append(Paragraph('Nếu để trống username hoặc password: hiển thị thông báo lỗi màu đỏ lên messageLabel.', item_style))
story.append(Paragraph('Nếu nhập đủ: hiển thị thông báo sẵn sàng đăng nhập màu xanh.', item_style))

# Bài 3
story.append(Paragraph('Bài 3: Thiết kế giao diện Danh sách phiên đấu giá (auction_list.fxml)', ex_title_style))
story.append(Paragraph('Dựng màn hình chính để người dùng theo dõi và tham gia đặt giá.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo tệp auction_list.fxml trong resources/fxml/ với layout VBox.', item_style))
story.append(Paragraph('Thêm ListView (fx:id="auctionListView") mở rộng theo chiều dọc để hiển thị danh sách các phiên.', item_style))
story.append(Paragraph('Thêm hàng dưới HBox gồm: Label "Giá đặt", TextField (fx:id="bidAmountField"), Button "Đặt giá" (onAction="#handlePlaceBid"), Button "Làm mới" (onAction="#refreshAuctions").', item_style))
story.append(Paragraph('Thêm Label (fx:id="statusLabel") ở dưới cùng để thông báo kết quả thao tác.', item_style))

# Bài 4
story.append(Paragraph('Bài 4: Cài đặt AuctionListController và kiểm tra giá đặt hợp lệ', ex_title_style))
story.append(Paragraph('Tiếp nhận số tiền đặt giá và ràng buộc dữ liệu phải là số dương hợp lệ.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp AuctionListController trong gui.controller liên kết với auction_list.fxml.', item_style))
story.append(Paragraph('Cài đặt phương thức @FXML public void handlePlaceBid():', item_style))
story.append(Paragraph('Kiểm tra ô bidAmountField không được để trống.', item_style))
story.append(Paragraph('Chuyển đổi chuỗi sang số thực bằng Double.parseDouble(input); bắt NumberFormatException để báo lỗi nếu nhập chữ cái.', item_style))
story.append(Paragraph('Kiểm tra giá trị phải lớn hơn 0 (amount > 0); nếu <= 0 thì thông báo lỗi lên statusLabel.', item_style))

# Bài 5
story.append(Paragraph('Bài 5: Điểm khởi động ứng dụng và liên kết FXML (MainApp)', ex_title_style))
story.append(Paragraph('Xây dựng lớp MainApp để khởi chạy môi trường JavaFX và tải giao diện ban đầu.', desc_style))
story.append(Paragraph('Yêu cầu:', req_label_style))
story.append(Paragraph('Tạo lớp MainApp kế thừa Application trong package gui.', item_style))
story.append(Paragraph('Cài đặt phương thức start(Stage stage):', item_style))
story.append(Paragraph('Dùng FXMLLoader.load(...) nạp tệp /fxml/login.fxml vào Scene kích thước 640x480.', item_style))
story.append(Paragraph('Đặt tiêu đề cửa sổ: "Online Auction System - Đấu Giá Trực Tuyến".', item_style))
story.append(Paragraph('Gán Scene vào stage và gọi stage.show() để hiển thị cửa sổ.', item_style))
story.append(Paragraph('Cài đặt hàm main(String[] args) gọi launch(args). Chạy thử bằng lệnh: mvn javafx:run.', item_style))

# Sinh tài liệu
doc.build(story, onFirstPage=add_footer, onLaterPages=add_footer)
print('Hoàn thành sinh tệp PDF tại:', pdf_path)
