# Lock Ordering Contract — Auction System

Quy ước thứ tự mua/giải phóng lock cho mọi luồng ghi state để tránh deadlock khi nhiều người dùng đặt giá đồng thời.

---

## 1. Danh sách Lock

| ID | Lock | Phạm vi | Cơ chế | Vị trí |
| --- | --- | --- | --- | --- |
| **L1** | `Auction.lock` | per-instance | `ReentrantLock` | `model/entity/Auction.java` |
| **L2** | `User` monitor | per-instance | `synchronized` method | `User.tryReserve`, `release`, `addRevenue`, `checkPassword` |
| **L3** | `ClientHandler` monitor | per-instance | `synchronized send()` | `server/ClientHandler.java` |
| **L4** | `ServerConnection` monitor | per-instance | `synchronized send()` | `client/network/ServerConnection.java` |
| **L5** | `ClientModel` monitor | static | `synchronized getInstance()` | `client/model/ClientModel.java` |

Các cấu trúc lock-free (`ConcurrentHashMap`, `CopyOnWriteArrayList`, `AtomicInteger`) không tham gia lock ordering.

---

## 2. Thứ tự mua Lock chính tắc

```mermaid
flowchart LR
    L2A["L2: User mới\ntryReserve()"] -->|"nhả L2, vào"| L1["L1: Auction\nlock()"]
    L1 -->|"unlock L1, sang"| L2B["L2: User cũ\nrelease()"]
    L2B -->|"sau cùng"| L3["L3: ClientHandler\nsend()"]
```

Quy tắc bất biến:
- **R1:** Luôn `User.tryReserve()` (**L2**) *trước* khi vào `Auction.lock` (**L1**). Không bao giờ giữ **L1** rồi mới mua **L2** của người đặt giá.
- **R2:** Không giữ **L1** khi gọi `notifyXxx(...)` tới `AuctionObserver`. Phải `lock.unlock()` trong `finally` trước khi notify.
- **R3:** Không giữ 2 lock **L2** của 2 User khác nhau cùng lúc. Reserve User mới xong → thoát **L1** → hoàn tiền User cũ.
- **R4:** `ClientHandler.send()` (**L3**) chỉ chạy từ observer chain hoặc request handler sau khi đã nhả **L1** và **L2**.
- **R5 (MySQL JDBC):** Mỗi luồng/thao tác dùng `Connection` riêng từ `DatabaseConnection` (không dùng chung 1 `Connection` static); transaction cập nhật DB khi đặt giá được gói gọn và không giữ lock chồng chéo với **L3**.
