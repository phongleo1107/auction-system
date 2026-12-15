# API Design — Auction System

Giao thức giữa **Client JavaFX** và **Server Socket** sử dụng TCP Socket + JSON dạng newline-delimited (NDJSON: 1 dòng = 1 JSON object, kết thúc bằng `\n`).

---

## 1. Transport Layer

| Mục | Giá trị |
| --- | --- |
| Protocol | TCP Socket |
| Default Port | `8888` (`AppConfig.SERVER_PORT`) |
| Encoding | UTF-8 |
| Frame | 1 dòng JSON = 1 message |
| Error Handling | Lỗi parse JSON trả về `Response` `ERROR`, không đóng connection |

---

## 2. Message Envelope

### Request (Client → Server)
```json
{
  "action": "PLACE_BID",
  "data": { "auctionId": "uuid", "amount": 1500000 },
  "requestId": "client-uuid"
}
```

### Response (Server → Client)
```json
{
  "action": "PLACE_BID",
  "status": "SUCCESS",
  "message": "Đặt giá thành công",
  "data": { "auctionId": "uuid", "currentPrice": 1500000 },
  "requestId": "client-uuid"
}
```
- `status`: `SUCCESS` | `ERROR` | `PUSH` (push event realtime không có `requestId`).

---

## 3. Authentication & AuthLevel

Mỗi `ClientHandler` giữ một `Session` (`userId`, `username`, `role`). `RequestRouter` kiểm tra `AuthLevel` trước khi gọi handler:

| Level | Yêu cầu | Action tiêu biểu |
| --- | --- | --- |
| `PUBLIC` | Không cần đăng nhập | `PING`, `LOGIN`, `REGISTER`, `LIST_AUCTIONS`, `GET_AUCTION`, `BID_HISTORY`, `WATCH_AUCTION`, `UNWATCH_AUCTION` |
| `USER` | Đã đăng nhập | `LOGOUT`, `GET_PROFILE`, `UPDATE_PASSWORD`, `TOP_UP`, `CREATE_ITEM`, `MY_ITEMS`, `CREATE_AUCTION`, `MY_AUCTIONS`, `CLOSE_MY_AUCTION`, `PAY_AUCTION`, `FORFEIT_AUCTION`, `PLACE_BID`, `SET_AUTO_BID`, `CANCEL_AUTO_BID` |
| `ADMIN` | Đăng nhập + `Role.ADMIN` | `LIST_USERS`, `BAN_USER`, `UNBAN_USER`, `ADMIN_CLOSE_AUCTION` |

---

## 4. Push Events Realtime (`AuctionEventManager`)

Khi Client theo dõi một phiên đấu giá, `AuctionEventManager` implement `AuctionObserver` để broadcast `Response` có `status = "PUSH"` (không có `requestId`) tới các `ClientHandler` đang subscribe phiên đó:

### `BID_PLACED`
```json
{
  "action": "BID_PLACED",
  "status": "PUSH",
  "message": "Có lượt đặt giá mới",
  "data": {
    "auctionId": "uuid",
    "bidId": "uuid",
    "bidderId": "uuid",
    "bidderName": "bob",
    "amount": 1500000,
    "currentPrice": 1500000,
    "totalBids": 4,
    "bidTime": "2026-12-03T17:00:00"
  }
}
```

### `AUCTION_EXTENDED` (Anti-Sniping)
```json
{
  "action": "AUCTION_EXTENDED",
  "status": "PUSH",
  "message": "Phiên đấu giá đã được gia hạn",
  "data": {
    "auctionId": "uuid",
    "newEndTime": "2026-12-03T17:01:00"
  }
}
```

### `AUCTION_CLOSED`
```json
{
  "action": "AUCTION_CLOSED",
  "status": "PUSH",
  "message": "Phiên đấu giá đã kết thúc",
  "data": {
    "auctionId": "uuid",
    "status": "FINISHED",
    "winnerId": "uuid",
    "auctionPrice": 1500000,
    "winnerName": "bob"
  }
}
```

### `FORCE_LOGOUT`
```json
{
  "action": "FORCE_LOGOUT",
  "status": "PUSH",
  "message": "Tài khoản đã bị khóa",
  "data": {
    "userId": "uuid",
    "reason": "Tài khoản đã bị khóa"
  }
}
```

---

## 5. Chi tiết Payload theo Action (`controller/`)

| Action | Controller | Request `data` | Response `data` |
| --- | --- | --- | --- |
| `PING` | `RequestRouter` | *(trống)* | `null` (`message: "PONG"`) |
| `LOGIN` | `UserController` | `username`, `password` | Safe User (`id`, `userId`, `username`, `fullName`, `email`, `role`, `status`, `balance`, `revenue`) |
| `REGISTER` | `UserController` | `username`, `password`, `email`, `fullName?`, `balance?` (`role` bị bỏ qua) | Safe User |
| `LOGOUT` | `UserController` | *(trống)* | `null` (xóa `Session`) |
| `GET_PROFILE` | `UserController` | *(trống, dùng `Session`)* | Safe User |
| `UPDATE_PASSWORD` | `UserController` | `oldPassword`, `newPassword` | `null` |
| `TOP_UP` | `UserController` | `amount` | Safe User (kèm `balance` mới) |
| `CREATE_ITEM` | `AuctionController` | `name`, `startingPrice`, `category?`, `description?`, `condition?`, `attributes?`, `imageUrl?` | Item DTO (`id`, `itemId`, `name`, `description`, `sellerId`, `startingPrice`, `category`, `condition`, `attributes`, `imageUrl?`) |
| `MY_ITEMS` | `AuctionController` | *(trống, dùng `Session`)* | `List<Item DTO>` |
| `LIST_AUCTIONS` | `AuctionController` | `status?`, `category?`, `keyword?` | `List<Auction DTO>` (dùng `Auction.getSnapshot()`, kèm `itemName`, `category`, `attributes`, `imageUrl?`, `sellerName`, `winnerName`, `minNextBid`, `remainingSeconds`) |
| `GET_AUCTION` | `AuctionController` | `auctionId` | Auction DTO |
| `CREATE_AUCTION` | `AuctionController` | `itemId`, `minBidStep`, `startTime?`, `endTime?` hoặc `durationMinutes` | Auction DTO |
| `MY_AUCTIONS` | `AuctionController` | *(trống, dùng `Session`)* | `List<Auction DTO>` |
| `CLOSE_MY_AUCTION` | `AuctionController` | `auctionId` | Auction DTO |
| `PAY_AUCTION` | `AuctionController` | `auctionId` | Auction DTO (`status: "PAID"`, kèm `balance` mới nhất của người thắng; cộng doanh thu người bán) |
| `FORFEIT_AUCTION` | `AuctionController` | `auctionId` | Auction DTO (`status: "CANCELED"`, kèm `penalty` 40% giá khởi điểm và `balance` sau hoàn chênh lệch) |
| `PLACE_BID` | `BidController` | `auctionId`, `amount` | Bid DTO (`id`, `bidId`, `auctionId`, `bidderId`, `bidderName`, `amount`, `bidTime`, `status`, `currentPrice`, `totalBids`) |
| `SET_AUTO_BID` | `BidController` | `auctionId`, `maxAmount`, `step?` | AutoBid DTO (`id`, `auctionId`, `bidderId`, `maxAmount`, `active`, `step?`) |
| `CANCEL_AUTO_BID` | `BidController` | `auctionId` | `{ "auctionId": "..." }` |
| `BID_HISTORY` | `BidController` | `auctionId` | `List<Bid DTO>` |
| `LIST_USERS` | `AdminController` | `keyword?` | `List<Safe User>` |
| `BAN_USER` | `AdminController` | `userId` | Safe User |
| `UNBAN_USER` | `AdminController` | `userId` | Safe User |
| `ADMIN_CLOSE_AUCTION` | `AdminController` | `auctionId` | Auction DTO |

> Lưu ý: Hiện tại 4 lớp `controller/` đã hoàn thiện và có unit test (`ServerControllerTest`); việc đăng ký route tương ứng trong `RequestRouter` thuộc phạm vi Server routing.

### Quy tắc bảo mật và giới hạn tiền

- `REGISTER` luôn tạo tài khoản với `Role.NORMAL`; trường `role` do Client gửi bị bỏ qua. Số dư khởi tạo tùy chọn không âm và tối đa `100000` (đơn vị tiền của ứng dụng); trường lớn hơn bị từ chối.
- Mỗi yêu cầu `TOP_UP` phải lớn hơn `0` và tối đa `100000`. Tài khoản `BANNED` không thể nạp tiền. Giới hạn áp dụng cho từng lần nạp.
- Tài khoản `BANNED` không thể tạo sản phẩm, tạo phiên, đóng phiên của mình hoặc nạp tiền; mọi Auto-Bid của tài khoản bị tắt khi Admin khóa tài khoản.

### Thuộc tính theo danh mục sản phẩm (`CREATE_ITEM`)

`attributes` là object tùy chọn. Nếu thiếu `attributes.brand` hoặc `attributes.model`, Controller lấy giá trị tương ứng ở root payload để tương thích Client cũ; giá trị trong `attributes` luôn được ưu tiên.

| `category` | Các khóa được hỗ trợ trong `attributes` |
| --- | --- |
| `ELECTRONICS` | `brand` (chuỗi), `model` (chuỗi), `warrantyMonths` (số nguyên không âm) |
| `ART` | `artist` (chuỗi), `yearCreated` (số nguyên không âm; fallback `year`), `medium` (chuỗi) |
| `VEHICLE` | `make` (chuỗi; fallback `brand`), `model` (chuỗi), `year` (số nguyên không âm), `mileageKm` (số nguyên không âm) |
| `OTHER` | Không có thuộc tính đặc thù; các khóa bị bỏ qua |
