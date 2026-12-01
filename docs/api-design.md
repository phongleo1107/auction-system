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
| `USER` | Đã đăng nhập | `LOGOUT`, `GET_PROFILE`, `UPDATE_PASSWORD`, `TOP_UP`, `CREATE_ITEM`, `MY_ITEMS`, `CREATE_AUCTION`, `MY_AUCTIONS`, `CLOSE_MY_AUCTION`, `PLACE_BID`, `SET_AUTO_BID`, `CANCEL_AUTO_BID` |
| `ADMIN` | Đăng nhập + `Role.ADMIN` | `LIST_USERS`, `BAN_USER`, `UNBAN_USER`, `ADMIN_CLOSE_AUCTION` |
