#!/usr/bin/env python3
"""
Tự động sinh tài liệu bài tập PDF hướng dẫn chi tiết Tuần 1.
Phong cách chuyên nghiệp, sư phạm, phân chia rõ ràng theo từng thành viên.
Sử dụng thư viện ReportLab với font DejaVuSans.
"""

import os
from reportlab.lib.pagesizes import A4
from reportlab.lib import colors
from reportlab.lib.styles import ParagraphStyle
from reportlab.platypus import SimpleDocTemplate, Paragraph, PageBreak, Preformatted, Spacer, Table, TableStyle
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
    leftMargin=50,
    rightMargin=50,
    topMargin=40,
    bottomMargin=36
)

# Kiểu dáng Typography
title_style = ParagraphStyle(
    'DocTitle',
    fontName='DejaVuSans-Bold',
    fontSize=18,
    leading=22,
    textColor=colors.HexColor('#0f172a'),
    alignment=1, # Center
    spaceAfter=4
)

subtitle_style = ParagraphStyle(
    'DocSubTitle',
    fontName='DejaVuSans',
    fontSize=10.5,
    leading=14.5,
    textColor=colors.HexColor('#334155'),
    alignment=1, # Center
    spaceAfter=12
)

section_heading = ParagraphStyle(
    'SectionHeading',
    fontName='DejaVuSans-Bold',
    fontSize=13,
    leading=17,
    textColor=colors.HexColor('#1e3a8a'),
    spaceBefore=10,
    spaceAfter=6,
    keepWithNext=True
)

part_style = ParagraphStyle(
    'PartTitle',
    fontName='DejaVuSans-Bold',
    fontSize=14,
    leading=18,
    textColor=colors.HexColor('#1e40af'),
    spaceBefore=8,
    spaceAfter=4,
    keepWithNext=True
)

part_sub_style = ParagraphStyle(
    'PartSub',
    fontName='DejaVuSans-Oblique',
    fontSize=9.5,
    leading=13.5,
    textColor=colors.HexColor('#475569'),
    spaceAfter=8,
    keepWithNext=True
)

ex_title_style = ParagraphStyle(
    'ExTitle',
    fontName='DejaVuSans-Bold',
    fontSize=11,
    leading=15,
    textColor=colors.HexColor('#0f172a'),
    spaceBefore=6,
    spaceAfter=2,
    keepWithNext=True
)

desc_style = ParagraphStyle(
    'DescText',
    fontName='DejaVuSans',
    fontSize=9.2,
    leading=13.2,
    textColor=colors.HexColor('#1e293b'),
    leftIndent=8,
    spaceAfter=3,
    keepWithNext=True
)

req_label_style = ParagraphStyle(
    'ReqLabel',
    fontName='DejaVuSans-Bold',
    fontSize=9.2,
    leading=13.2,
    textColor=colors.HexColor('#0f172a'),
    leftIndent=8,
    spaceBefore=2,
    spaceAfter=1.5,
    keepWithNext=True
)

item_style = ParagraphStyle(
    'ItemText',
    fontName='DejaVuSans',
    fontSize=9,
    leading=13,
    textColor=colors.HexColor('#334155'),
    leftIndent=16,
    spaceAfter=2
)

test_tip_style = ParagraphStyle(
    'TestTip',
    fontName='DejaVuSans-Oblique',
    fontSize=8.5,
    leading=12,
    textColor=colors.HexColor('#0369a1'),
    leftIndent=16,
    spaceBefore=1.5,
    spaceAfter=3
)

defense_style = ParagraphStyle(
    'DefenseTip',
    fontName='DejaVuSans',
    fontSize=8.5,
    leading=12,
    textColor=colors.HexColor('#854d0e'),
    leftIndent=16,
    spaceBefore=1,
    spaceAfter=4
)

guide_box_style = ParagraphStyle(
    'GuideBox',
    fontName='DejaVuSans',
    fontSize=9,
    leading=13.5,
    textColor=colors.HexColor('#0f172a'),
    leftIndent=6,
    rightIndent=6
)

code_style = ParagraphStyle(
    'CodeText',
    fontName='DejaVuSansMono',
    fontSize=8.2,
    leading=11,
    textColor=colors.HexColor('#0f172a'),
    leftIndent=18,
    spaceBefore=2,
    spaceAfter=3
)

def add_footer(canvas, doc):
    canvas.saveState()
    canvas.setFont('DejaVuSans', 8.5)
    canvas.setFillColor(colors.HexColor('#64748b'))
    canvas.drawString(50, 24, 'Dự án Hệ thống Đấu giá Trực tuyến (Auction System) – Bài tập Tuần 1')
    canvas.drawRightString(A4[0] - 50, 24, f'Trang {doc.page}')
    canvas.setStrokeColor(colors.HexColor('#cbd5e1'))
    canvas.setLineWidth(0.5)
    canvas.line(50, 34, A4[0] - 50, 34)
    canvas.restoreState()

story = []

# ==================== TRANG MỞ ĐẦU: HƯỚNG DẪN ĐIỀU HƯỚNG ====================
story.append(Paragraph('Hệ thống Đấu giá Trực tuyến – Kế Hoạch Tuần 1', title_style))
story.append(Paragraph('Khởi tạo Kiến trúc & Tự Xây dựng Nghiệp vụ Cốt lõi từ Đầu · <b>Hạn nộp: 05/11</b>', subtitle_style))

intro_text = """<b>Mục tiêu đào tạo:</b> Mục tiêu cao nhất của Tuần 1 là từng thành viên trong nhóm <b>tự tay xây dựng</b> các thuộc tính (attributes), khai báo tham số constructor, và tự viết thuật toán cho các hàm từ con số 0. Điều này giúp các bạn hiểu tường tận nguyên lý hoạt động của từng dòng code, tự tin giải thích và vấn đáp bảo vệ đồ án."""
story.append(Paragraph(intro_text, desc_style))

guide_html = """<b>KIM CHỈ NAM SỬ DỤNG MÃ NGUỒN SKELETON (ĐIỀU HƯỚNG DỰ ÁN):</b><br/>
• <b>Không bị ngợp bởi mã nguồn:</b> Toàn bộ mã nguồn dự án đã được tổ chức sẵn cấu trúc thư mục, tên lớp, interface và hệ thống chú thích Javadoc cực kỳ chi tiết (Mục đích, Lý do thiết kế, Gợi ý triển khai). Hãy coi đây là <i>"bản đồ dẫn đường" (Navigation)</i> chứ không phải code hoàn chỉnh.<br/>
• <b>Nhiệm vụ của bạn trong từng lớp:</b><br/>
  1. <b>Khai báo thuộc tính (Attributes):</b> Đọc chú thích <code>// TODO</code> đầu mỗi file, tham chiếu <code>PRD.md</code> và sơ đồ lớp Mermaid để tự tay khai báo các biến private/protected.<br/>
  2. <b>Tự viết Constructor & Getter/Setter:</b> Tự thiết lập tham số đầu vào, gọi <code>super(...)</code> và gán dữ liệu.<br/>
  3. <b>Cài đặt logic nghiệp vụ:</b> Thay thế các dòng <code>throw new UnsupportedOperationException("TODO")</code> bằng thuật toán thực tế của bạn.<br/>
• <b>Kiểm thử TDD (Test-Driven Development):</b> Dự án đi kèm bộ kiểm thử tự động <code>SkeletonTest.java</code>. Mỗi khi hoàn thành một bài tập, hãy chạy lệnh test tương ứng để nghiệm thu ngay sản phẩm của mình!"""

table_data = [[Paragraph(guide_html, guide_box_style)]]
guide_table = Table(table_data, colWidths=[A4[0] - 100])
guide_table.setStyle(TableStyle([
    ('BACKGROUND', (0,0), (-1,-1), colors.HexColor('#f0f9ff')),
    ('BOX', (0,0), (-1,-1), 1, colors.HexColor('#0284c7')),
    ('TOPPADDING', (0,0), (-1,-1), 7),
    ('BOTTOMPADDING', (0,0), (-1,-1), 7),
    ('LEFTPADDING', (0,0), (-1,-1), 10),
    ('RIGHTPADDING', (0,0), (-1,-1), 10),
]))
story.append(guide_table)
story.append(Spacer(1, 8))

# Bảng phân công nhanh
story.append(Paragraph('Bảng Phân Công Nhiệm Vụ 4 Thành Viên', section_heading))
assign_data = [
    [Paragraph('<b>Thành viên</b>', item_style), Paragraph('<b>Mảng phụ trách</b>', item_style), Paragraph('<b>Package mã nguồn</b>', item_style), Paragraph('<b>Mục tiêu Tuần 1</b>', item_style)],
    [Paragraph('Nguyễn Văn Toàn', item_style), Paragraph('Domain / OOP', item_style), Paragraph('<code>model</code>, <code>factory</code>', item_style), Paragraph('Thực thể, kế thừa, đa hình, Factory Method & Auction', item_style)],
    [Paragraph('Lê Hải Phong', item_style), Paragraph('Logic & Data', item_style), Paragraph('<code>service</code>, <code>dao</code>, <code>exception</code>', item_style), Paragraph('Singleton AuctionManager, Custom Exception & FileDAO', item_style)],
    [Paragraph('Vũ Hoàng Anh', item_style), Paragraph('Server & Network', item_style), Paragraph('<code>network</code>, <code>observer</code>', item_style), Paragraph('Gói tin Request/Response, Server đa luồng & Observer', item_style)],
    [Paragraph('Nguyễn Đình Tú', item_style), Paragraph('Client GUI', item_style), Paragraph('<code>gui</code>, <code>resources/fxml</code>', item_style), Paragraph('JavaFX FXML, Controller đăng nhập & đặt giá', item_style)]
]
t_assign = Table(assign_data, colWidths=[105, 95, 120, 175])
t_assign.setStyle(TableStyle([
    ('BACKGROUND', (0,0), (-1,0), colors.HexColor('#e2e8f0')),
    ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor('#94a3b8')),
    ('TOPPADDING', (0,0), (-1,-1), 4),
    ('BOTTOMPADDING', (0,0), (-1,-1), 4),
    ('LEFTPADDING', (0,0), (-1,-1), 6),
    ('RIGHTPADDING', (0,0), (-1,-1), 6),
]))
story.append(t_assign)

story.append(PageBreak())

# ==================== PHẦN 1: NGUYỄN VĂN TOÀN ====================
story.append(Paragraph('Phần 1: Nguyễn Văn Toàn (Domain & Mô hình OOP)', part_style))
story.append(Paragraph('Mục đích: Thiết kế nền tảng dữ liệu nghiệp vụ, áp dụng 4 tính chất OOP và Factory Pattern.', part_sub_style))

# Bài 1
story.append(Paragraph('Bài 1: Lớp cơ sở Entity và phân cấp Người dùng (User, Bidder, Seller, Admin)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Định hình toàn bộ tài khoản đăng nhập và thực thể có mốc thời gian.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>Entity.java</code>: Tự khai báo 2 thuộc tính <code>protected String id;</code> và <code>protected LocalDateTime createdAt;</code>. Cài đặt constructor và getter/setter.', item_style))
story.append(Paragraph('• Mở <code>User.java</code>: Kế thừa <code>Entity</code>, tự khai báo <code>username, password, fullName</code> (String, protected). Khai báo phương thức trừu tượng <code>public abstract String getRoleName();</code>.', item_style))
story.append(Paragraph('• Mở <code>Bidder.java</code>, <code>Seller.java</code>, <code>Admin.java</code>: Kế thừa <code>User</code>, gọi constructor cha qua <code>super(...)</code> và override <code>getRoleName()</code> trả về lần lượt "BIDDER", "SELLER", "ADMIN".', item_style))
story.append(Paragraph('✓ <b>Kiểm thử độc lập:</b> Chạy lệnh <code>mvn test -Dtest=SkeletonTest#testUserInheritanceAndPolymorphism</code>.', test_tip_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Phân biệt <code>protected</code> và <code>private</code>. Giải thích tính đa hình khi gọi <code>user.getRoleName()</code> trên biến kiểu cha <code>User</code>.', defense_style))

# Bài 2
story.append(Paragraph('Bài 2: Cây phân cấp Sản phẩm đấu giá (Item, Electronics, Art, Vehicle)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Đại diện cho mọi món hàng được đăng bán trên sàn thương mại.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>Item.java</code>: Kế thừa <code>Entity</code>, tự khai báo <code>protected String name, description; protected double startingPrice;</code>. Khai báo <code>public abstract String getItemType();</code>.', item_style))
story.append(Paragraph('• Mở <code>Electronics.java</code>: Bổ sung <code>brand (String)</code>, <code>warrantyMonths (int)</code>, override <code>getItemType()</code> trả về "ELECTRONICS".', item_style))
story.append(Paragraph('• Mở <code>Art.java</code>: Bổ sung <code>artist (String)</code>, <code>creationYear (int)</code>, override <code>getItemType()</code> trả về "ART".', item_style))
story.append(Paragraph('• Mở <code>Vehicle.java</code>: Bổ sung <code>brand (String)</code>, <code>manufactureYear (int)</code>, override <code>getItemType()</code> trả về "VEHICLE".', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Tại sao <code>Item</code> nên là lớp trừu tượng (abstract class) mà không phải interface?', defense_style))

# Bài 3
story.append(Paragraph('Bài 3: Khởi tạo sản phẩm với Factory Method (ItemFactory)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Tách rời quy trình khởi tạo đồ vật khỏi tầng giao diện và logic mạng.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>ItemFactory.java</code>: Cài đặt phương thức <code>createItem(String type)</code>:', item_style))
story.append(Paragraph('  - Kiểm tra nếu <code>type == null</code> ném <code>IllegalArgumentException("Loại sản phẩm không được rỗng")</code>.', item_style))
story.append(Paragraph('  - Dùng switch-case kiểm tra type (không phân biệt hoa/thường) để <code>new Electronics()</code>, <code>new Art()</code>, <code>new Vehicle()</code>.', item_style))
story.append(Paragraph('  - Trường hợp default: ném <code>IllegalArgumentException("Loại không hợp lệ")</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>createItem(type, id, name, desc, price)</code>: Tái sử dụng hàm trên và gán thông số ban đầu.', item_style))
story.append(Paragraph('✓ <b>Kiểm thử độc lập:</b> Chạy lệnh <code>mvn test -Dtest=SkeletonTest#testItemFactoryAndPolymorphism</code>.', test_tip_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Lợi ích của Factory Pattern khi trong tương lai hệ thống muốn bổ sung loại sản phẩm thứ 4 (ví dụ <code>RealEstate</code>).', defense_style))

# Bài 4
story.append(Paragraph('Bài 4: Giao dịch đặt giá (BidTransaction) và Trạng thái phiên (AuctionStatus)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Lưu vết lịch sử đấu giá (Audit trail) phục vụ tính công bằng và minh bạch.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>BidTransaction.java</code>: Tự khai báo các thuộc tính private: <code>id, auctionId, bidderId</code> (String), <code>amount</code> (double), <code>timestamp</code> (LocalDateTime). Tự viết constructor và getter/setter.', item_style))
story.append(Paragraph('• Đọc hiểu enum <code>AuctionStatus</code>: 5 trạng thái vòng đời (OPEN -> RUNNING -> FINISHED -> PAID / CANCELED).', item_style))

# Bài 5
story.append(Paragraph('Bài 5: Quản lý phiên đấu giá và logic đặt giá (Auction)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Trọng tâm nghiệp vụ sàn đấu giá, kiểm soát và xác nhận người dẫn đầu.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>Auction.java</code>: Tự khai báo các thuộc tính liên kết: <code>Item item, Seller seller, double currentPrice, Bidder currentWinner, LocalDateTime endTime, AuctionStatus status, List&lt;BidTransaction&gt; bidHistory</code>.', item_style))
story.append(Paragraph('• Trong constructor: Gán <code>currentPrice = item.getStartingPrice()</code> và <code>status = AuctionStatus.OPEN</code>.', item_style))
story.append(Paragraph('• Cài đặt logic phương thức <code>public synchronized void placeBid(Bidder bidder, double amount)</code>:', item_style))
story.append(Paragraph('  1. Nếu <code>status != AuctionStatus.RUNNING</code> ➔ ném <code>AuctionClosedException</code>.', item_style))
story.append(Paragraph('  2. Nếu <code>amount &lt;= currentPrice</code> ➔ ném <code>InvalidBidException</code>.', item_style))
story.append(Paragraph('  3. Hợp lệ: cập nhật <code>currentPrice = amount</code>, <code>currentWinner = bidder</code>, tạo <code>BidTransaction</code> mới thêm vào <code>bidHistory</code>.', item_style))
story.append(Paragraph('✓ <b>Kiểm thử độc lập:</b> Chạy lệnh <code>mvn test -Dtest=SkeletonTest#testAuctionBiddingFlowAndExceptions</code>.', test_tip_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Vì sao hàm <code>placeBid</code> bắt buộc phải có từ khóa <code>synchronized</code>? Hiện tượng Lost Update là gì?', defense_style))

story.append(PageBreak())

# ==================== PHẦN 2: LÊ HẢI PHONG ====================
story.append(Paragraph('Phần 2: Lê Hải Phong (Logic Nghiệp vụ & Lưu trữ Dữ liệu)', part_style))
story.append(Paragraph('Mục đích: Xây dựng Singleton Service quản lý bộ nhớ, kiểm soát ngoại lệ và lưu tệp nhị phân.', part_sub_style))

# Bài 1
story.append(Paragraph('Bài 1: Xây dựng hệ thống ngoại lệ tùy biến (Custom Exception)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Bắt đúng lỗi nghiệp vụ, tránh nhầm lẫn giữa lỗi cú pháp và vi phạm quy tắc sàn.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>InvalidBidException.java</code>, <code>AuctionClosedException.java</code>, <code>AuthenticationException.java</code> trong package <code>exception</code>.', item_style))
story.append(Paragraph('• Kế thừa lớp <code>java.lang.Exception</code>, khai báo <code>private static final long serialVersionUID = 1L;</code>.', item_style))
story.append(Paragraph('• Viết constructor nhận <code>String message</code> và gọi <code>super(message);</code>.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Sự khác biệt giữa Checked Exception và Unchecked Exception (RuntimeException)?', defense_style))

# Bài 2
story.append(Paragraph('Bài 2: Triển khai AuctionManager theo Singleton Pattern', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Đảm bảo toàn server chỉ tồn tại duy nhất một "bộ não" quản lý trạng thái dữ liệu.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>AuctionManager.java</code>: Tự khai báo các trường:', item_style))
code_mgr_fields = """private static AuctionManager instance;
private final Map<String, User> users = new ConcurrentHashMap<>();
private final Map<String, Auction> auctions = new ConcurrentHashMap<>();"""
story.append(Preformatted(code_mgr_fields, code_style))
story.append(Paragraph('• Đặt phạm vi <code>private AuctionManager() {}</code> để ngăn chặn khởi tạo ngoài bằng từ khóa <code>new</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>public static synchronized AuctionManager getInstance()</code>: Nếu <code>instance == null</code> thì khởi tạo mới.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Tại sao lại dùng <code>ConcurrentHashMap</code> thay vì <code>HashMap</code> thông thường trên Server đa luồng?', defense_style))

# Bài 3
story.append(Paragraph('Bài 3: Quản lý người dùng và tạo phiên đấu giá trong AuctionManager', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Cung cấp các thao tác CRUD cơ bản trên bộ nhớ RAM của máy chủ.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Cài đặt <code>registerUser(User user)</code>: Lưu user vào bảng băm <code>users</code> với key là <code>username</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>findUserByUsername(String username)</code>: Trả về đối tượng User tương ứng từ <code>users</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>createAuction(Auction auction)</code>: Lưu phiên vào bảng băm <code>auctions</code> với key là <code>auction.getId()</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>getAuction(String id)</code> và <code>getAllAuctions()</code>: Trả về danh sách toàn bộ các phiên.', item_style))

# Bài 4
story.append(Paragraph('Bài 4: Điều phối xử lý đặt giá an toàn luồng (placeBid)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Tầng Service xác thực quyền hạn trước khi chuyển giao dịch cho Model.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Cài đặt <code>placeBid(String auctionId, String bidderId, double amount)</code>:', item_style))
story.append(Paragraph('  1. Tìm Auction trong <code>auctions</code>; nếu không thấy ném <code>IllegalArgumentException("Không tìm thấy phiên")</code>.', item_style))
story.append(Paragraph('  2. Tìm User trong <code>users</code>; nếu không phải <code>instanceof Bidder</code> ném <code>AuthenticationException("Chỉ Bidder mới có quyền")</code>.', item_style))
story.append(Paragraph('  3. Gọi <code>auction.placeBid(bidder, amount)</code>.', item_style))
story.append(Paragraph('✓ <b>Kiểm thử độc lập:</b> Chạy lệnh <code>mvn test -Dtest=SkeletonTest#testAuctionManagerSingletonAndService</code>.', test_tip_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Tại sao không để Controller gọi thẳng vào Auction mà phải qua tầng AuctionManager?', defense_style))

# Bài 5
story.append(Paragraph('Bài 5: Đọc và ghi dữ liệu ra tệp bằng Java Serialization (FileDAO)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Lưu trữ trạng thái hệ thống lâu dài (Persistence) mà không cần cấu hình SQL.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>FileDAO.java</code>: Cài đặt hai phương thức với try-with-resources:', item_style))
story.append(Paragraph('  - <code>save(String filePath, Object data)</code>: Tạo thư mục cha nếu chưa có; mở <code>ObjectOutputStream(FileOutputStream)</code> ghi <code>data</code>.', item_style))
story.append(Paragraph('  - <code>load(String filePath)</code>: Kiểm tra file tồn tại; mở <code>ObjectInputStream(FileInputStream)</code> đọc và trả về object.', item_style))
story.append(Paragraph('✓ <b>Kiểm thử độc lập:</b> Chạy lệnh <code>mvn test -Dtest=SkeletonTest#testFileDAOSerialization</code>.', test_tip_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Cơ chế Java Serialization hoạt động như thế nào? Ý nghĩa của trường <code>serialVersionUID</code>?', defense_style))

story.append(PageBreak())

# ==================== PHẦN 3: VŨ HOÀNG ANH ====================
story.append(Paragraph('Phần 3: Vũ Hoàng Anh (Giao thức Mạng & Socket Server)', part_style))
story.append(Paragraph('Mục đích: Xây dựng máy chủ TCP đa luồng, chuẩn hóa gói tin ObjectStream và kiến trúc Observer.', part_sub_style))

# Bài 1
story.append(Paragraph('Bài 1: Thiết kế gói tin giao thức truyền tải (Request & Response)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Định dạng chuẩn hóa (Protocol DTO) để Client và Server trao đổi qua Socket.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>Request.java</code>: Tự khai báo <code>private String action; private Object payload;</code> (implements Serializable).', item_style))
story.append(Paragraph('• Mở <code>Response.java</code>: Tự khai báo <code>private boolean success; private String message; private Object data;</code>.', item_style))
story.append(Paragraph('• Cài đặt constructor đầy đủ và các getter/setter.', item_style))
story.append(Paragraph('✓ <b>Kiểm thử độc lập:</b> Chạy lệnh <code>mvn test -Dtest=SkeletonTest#testProtocolRequestResponse</code>.', test_tip_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Vì sao cả <code>Request</code> và <code>Response</code> đều bắt buộc phải <code>implements Serializable</code>?', defense_style))

# Bài 2
story.append(Paragraph('Bài 2: Khởi chạy Socket Server lắng nghe kết nối (Server)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Tiếp nhận đồng thời nhiều người kết nối qua mạng TCP/IP.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>Server.java</code>: Tự khai báo <code>port, running (volatile boolean), serverSocket, clients (List&lt;ClientHandler&gt;)</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>start(int port)</code>: Mở <code>ServerSocket(port)</code>; trong vòng lặp <code>while(running)</code> gọi <code>accept()</code>, tạo <code>ClientHandler</code> và khởi chạy luồng: <code>new Thread(handler).start()</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>stop()</code>: Gán <code>running = false</code> và đóng an toàn <code>serverSocket</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>removeClient(ClientHandler ch)</code>: Xóa client khỏi danh sách với <code>synchronized(clients)</code>.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Tại sao từ khóa <code>volatile</code> được dùng cho biến <code>running</code>?', defense_style))

# Bài 3
story.append(Paragraph('Bài 3: Xử lý Client đa luồng với Runnable (ClientHandler)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Đại diện cho luồng phục vụ riêng biệt của từng client, tránh nghẽn server.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>ClientHandler.java</code> (implements <code>Runnable, Observer</code>):', item_style))
story.append(Paragraph('• Tự khai báo: <code>socket, server, out (ObjectOutputStream), in (ObjectInputStream), running</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>run()</code>:', item_style))
story.append(Paragraph('  1. Khởi tạo <code>out = new ObjectOutputStream(socket.getOutputStream()); out.flush();</code> (bắt buộc flush trước!).', item_style))
story.append(Paragraph('  2. Khởi tạo <code>in = new ObjectInputStream(socket.getInputStream());</code>.', item_style))
story.append(Paragraph('  3. Lặp đọc <code>Request</code>, gọi <code>handleRequest(request)</code> và gửi phản hồi qua <code>sendResponse(response)</code>.', item_style))
story.append(Paragraph('  4. Trong khối <code>finally</code>: gọi <code>close()</code> để giải phóng tài nguyên và dọn dẹp.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Vì sao phải khởi tạo và <code>flush()</code> ObjectOutputStream trước khi khởi tạo ObjectInputStream?', defense_style))

# Bài 4
story.append(Paragraph('Bài 4: Thiết lập kết nối Socket phía Client (ServerConnection)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Cung cấp giao diện mạng đơn giản cho giao diện JavaFX gọi gửi lệnh lên Server.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>ServerConnection.java</code>: Tự khai báo <code>socket, out, in</code>.', item_style))
story.append(Paragraph('• Cài đặt <code>connect(host, port)</code>: Mở <code>new Socket(host, port)</code> và thiết lập 2 luồng I/O.', item_style))
story.append(Paragraph('• Cài đặt <code>sendRequest(Request req)</code>: Gửi Request, gọi <code>flush()</code>, chờ đọc <code>Response</code> trả về đồng bộ.', item_style))
story.append(Paragraph('• Cài đặt <code>isConnected()</code> và <code>disconnect()</code>: Đóng socket và các luồng an toàn.', item_style))

# Bài 5
story.append(Paragraph('Bài 5: Áp dụng Observer Pattern cho cơ chế Broadcast Realtime', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Khi có người đặt giá mới, Server tự động bắn thông báo tức thời tới mọi người xem.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Đọc hiểu interface <code>Observer</code> (có hàm <code>void update(Object event)</code>) và <code>Subject</code>.', item_style))
story.append(Paragraph('• Trong <code>ClientHandler</code>: Cài đặt <code>update(Object event)</code> để đóng gói sự kiện thành <code>Response(true, "BROADCAST_UPDATE", event)</code> và gửi về client qua <code>sendResponse()</code>.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Ưu điểm của kiến trúc Observer / Push Notification so với kỹ thuật Polling liên tục từ Client?', defense_style))

story.append(PageBreak())

# ==================== PHẦN 4: NGUYỄN ĐÌNH TÚ ====================
story.append(Paragraph('Phần 4: Nguyễn Đình Tú (Giao diện JavaFX Client)', part_style))
story.append(Paragraph('Mục đích: Xây dựng màn hình đăng nhập, danh sách phiên đấu giá theo chuẩn MVC và kiểm tra dữ liệu.', part_sub_style))

# Bài 1
story.append(Paragraph('Bài 1: Thiết kế giao diện Đăng nhập (login.fxml)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Cửa ngõ đầu tiên để người dùng xác thực danh tính vào hệ thống sàn.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở file <code>resources/fxml/login.fxml</code> bằng SceneBuilder hoặc VS Code.', item_style))
story.append(Paragraph('• Sử dụng layout chính là <code>VBox</code> căn giữa (alignment="CENTER") với khoảng cách spacing="12".', item_style))
story.append(Paragraph('• Đảm bảo gắn đúng các định danh: <code>fx:id="usernameField"</code>, <code>fx:id="passwordField"</code>, <code>fx:id="messageLabel"</code>.', item_style))
story.append(Paragraph('• Gắn nút Đăng nhập với sự kiện: <code>onAction="#handleLogin"</code> và khai báo controller: <code>LoginController</code>.', item_style))

# Bài 2
story.append(Paragraph('Bài 2: Cài đặt LoginController và kiểm tra form đăng nhập', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Tiếp nhận hành vi người dùng, ngăn chặn việc gửi dữ liệu rác lên máy chủ.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>LoginController.java</code>: Tự khai báo các trường liên kết FXML:', item_style))
code_login_ctrl = """@FXML private TextField usernameField;
@FXML private PasswordField passwordField;
@FXML private Label messageLabel;"""
story.append(Preformatted(code_login_ctrl, code_style))
story.append(Paragraph('• Cài đặt <code>handleLogin()</code>:', item_style))
story.append(Paragraph('  1. Lấy dữ liệu người dùng nhập: <code>usernameField.getText().trim()</code>, <code>passwordField.getText().trim()</code>.', item_style))
story.append(Paragraph('  2. Nếu để trống một trong 2 trường: gọi <code>setMessage("Vui lòng điền đủ thông tin!", true)</code>.', item_style))
story.append(Paragraph('  3. Nếu nhập đủ: thông báo sẵn sàng đăng nhập màu xanh.', item_style))
story.append(Paragraph('• Cài đặt <code>setMessage(String msg, boolean isError)</code>: Đổi style màu chữ (đỏ nếu lỗi, xanh nếu thành công).', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Giải thích mô hình MVC trong JavaFX: Đâu là Model, View, Controller?', defense_style))

# Bài 3
story.append(Paragraph('Bài 3: Thiết kế giao diện Danh sách phiên đấu giá (auction_list.fxml)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Bảng điện tử chính để người dùng theo dõi và đặt giá trực tiếp.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>resources/fxml/auction_list.fxml</code>:', item_style))
story.append(Paragraph('• Đặt một <code>ListView&lt;String&gt;</code> với <code>fx:id="auctionListView"</code> để hiển thị các phiên đấu giá.', item_style))
story.append(Paragraph('• Thêm thanh công cụ <code>HBox</code> bên dưới gồm: Label "Giá đặt", TextField <code>fx:id="bidAmountField"</code>, Button "Đặt giá" (<code>onAction="#handlePlaceBid"</code>), Button "Làm mới" (<code>onAction="#refreshAuctions"</code>).', item_style))
story.append(Paragraph('• Thêm <code>Label fx:id="statusLabel"</code> ở cuối màn hình để phản hồi trạng thái giao dịch.', item_style))

# Bài 4
story.append(Paragraph('Bài 4: Cài đặt AuctionListController và kiểm tra giá đặt hợp lệ', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Ràng buộc dữ liệu người dùng nhập, ngăn chặn các giá trị âm hoặc sai định dạng số.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>AuctionListController.java</code>: Tự khai báo các trường <code>@FXML</code> tương ứng.', item_style))
story.append(Paragraph('• Cài đặt <code>handlePlaceBid()</code>:', item_style))
story.append(Paragraph('  1. Kiểm tra <code>bidAmountField</code> không được để trống.', item_style))
story.append(Paragraph('  2. Chuyển đổi chuỗi sang số bằng <code>Double.parseDouble(...)</code> trong khối <code>try-catch (NumberFormatException)</code> để bắt lỗi nhập chữ cái.', item_style))
story.append(Paragraph('  3. Kiểm tra số tiền phải dương (<code>amount &gt; 0</code>); nếu &lt;= 0 báo lỗi lên <code>statusLabel</code>.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Tại sao cần kiểm tra dữ liệu ở cả 2 phía: Client GUI (Frontend) và Server Service (Backend)?', defense_style))

# Bài 5
story.append(Paragraph('Bài 5: Điểm khởi động ứng dụng và liên kết FXML (MainApp)', ex_title_style))
story.append(Paragraph('<b>Ý nghĩa trong hệ thống:</b> Khởi chạy luồng đồ họa JavaFX Application Thread.', desc_style))
story.append(Paragraph('Yêu cầu thực hiện từ đầu:', req_label_style))
story.append(Paragraph('• Mở <code>MainApp.java</code> (kế thừa <code>Application</code>):', item_style))
story.append(Paragraph('• Cài đặt phương thức <code>start(Stage stage)</code>:', item_style))
code_main_app = """stage.setTitle("Online Auction System - Đấu Giá Trực Tuyến");
Parent root = FXMLLoader.load(getClass().getResource("/fxml/login.fxml"));
stage.setScene(new Scene(root, 640, 480));
stage.show();"""
story.append(Preformatted(code_main_app, code_style))
story.append(Paragraph('• Chạy thử giao diện bằng lệnh Maven: <code>mvn javafx:run</code>.', item_style))
story.append(Paragraph('★ <b>Trọng tâm vấn đáp:</b> Vòng đời của một ứng dụng JavaFX (<code>init()</code> -> <code>start()</code> -> <code>stop()</code>).', defense_style))

# Sinh tài liệu
doc.build(story, onFirstPage=add_footer, onLaterPages=add_footer)
print('Hoàn thành sinh tệp PDF chất lượng cao tại:', pdf_path)
