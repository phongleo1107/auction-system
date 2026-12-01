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

```text
L2(User: reserver) → L1(Auction) → L2(User: prev leader) → L3(ClientHandler)
```

Quy tắc bất biến:
- **R1:** Luôn `User.tryReserve()` (**L2**) *trước* khi vào `Auction.lock` (**L1**). Không bao giờ giữ **L1** rồi mới mua **L2** của người đặt giá.
- **R2:** Không giữ **L1** khi gọi `notifyXxx(...)` tới `AuctionObserver`. Phải `lock.unlock()` trong `finally` trước khi notify.
- **R3:** Không giữ 2 lock **L2** của 2 User khác nhau cùng lúc. Reserve User mới xong → thoát **L1** → hoàn tiền User cũ.
- **R4:** `ClientHandler.send()` (**L3**) chỉ chạy từ observer chain hoặc request handler sau khi đã nhả **L1** và **L2**.
