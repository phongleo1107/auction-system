package com.team.auction.dao;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.List;


import com.team.auction.model.Auction;
import com.team.auction.model.User;

/**
 * Mục đích: Lưu một bản chụp độc lập của danh sách người dùng và phiên đấu giá.
 * Lý do: Cho phép lưu hoặc khôi phục dữ liệu mà thay đổi ở dữ liệu gốc không làm
 * thay đổi snapshot.
 * Triển khai: Sao chép đồng thời hai danh sách bằng Java Serialization để giữ
 * nguyên các tham chiếu dùng chung trong object graph.
 */
public class AuctionSnapshot implements Serializable{
    private static final long serialVersionUID = 1L;
    // Final giúp bảo đảm tham chiếu tới danh sách không bị thay thế.
    private final List<User> users;
    private final List<Auction> auctions;

    /**
     * Tạo snapshot bằng cách serialize rồi deserialize dữ liệu trong bộ nhớ.
     * Hai danh sách được xử lý cùng nhau để các quan hệ tham chiếu giữa chúng
     * được giữ nguyên trong bản sao.
     *
     * @param users danh sách người dùng cần đưa vào snapshot
     * @param auctions danh sách phiên đấu giá cần đưa vào snapshot
     * @throws IllegalArgumentException nếu một trong hai danh sách là {@code null}
     * @throws IllegalStateException nếu không thể sao chép dữ liệu bằng Serialization
     */
    public AuctionSnapshot(List<User> users, List<Auction> auctions) {
    if (users == null || auctions == null) {
        throw new IllegalArgumentException("users và auctions không được null.");
    }

    SnapshotData data = new SnapshotData(users, auctions);

    /** Lý do sử dụng ByteArrayOutputStream và Serialization:
        * Tạo 1 bản sao bộ nhớ tạm thời cho deep copy sử dụng Serialization.
        * Deep Copy: phải xử lý đúng subtype (Bidder, Seller..) và giữ liên kết giữa users và auctions.
     */

    try (
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); // tạo vùng chứa byte trong bộ nhớ
        ObjectOutputStream output = new ObjectOutputStream(bytes) // đưa output vào mảng bytes đã tạo
    ) {
        output.writeObject(data); // Serialize Snapshot dưới dạng byte vào bộ nhớ (ByteArrayOutputStream).

        try (
            /** toByteArray() lấy toàn bộ dữ liệu đã ghi vào ByteArrayOutputStream và trả về dưới dạng byte[] */
            ByteArrayInputStream inputBytes =
                new ByteArrayInputStream(bytes.toByteArray());
            ObjectInputStream input =
                new ObjectInputStream(inputBytes) // trả về Object
        ) {
            SnapshotData copy = (SnapshotData) input.readObject(); // typecast Object thành Snapshot, readObject tạo Object mới từ byte
            this.users = copy.users;
            this.auctions = copy.auctions;
        }
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("Không thể tạo bản sao snapshot.", e);
        }
    }

    /**
     * Vật chứa tạm để serialize hai danh sách trong cùng một object graph.
     * Lớp này chỉ phục vụ nội bộ khi tạo snapshot và không phải API cho Server.
     */
    private static class SnapshotData implements Serializable {
        private static final long serialVersionUID = 1L;

        private final List<User> users;
        private final List<Auction> auctions;

        private SnapshotData(List<User> users, List<Auction> auctions) {
            this.users = users;
            this.auctions = auctions;
        }
    }

    /** @return danh sách người dùng đã được sao chép vào snapshot */
    public List<User> getUsers() { return users; }

    /** @return danh sách phiên đấu giá đã được sao chép vào snapshot */
    public List<Auction> getAuctions() { return auctions; }

    /** Tạo Snapshot khi Server đóng */
    public static void createSnapshot(List<User> users, List<Auction> auctions) {
        AuctionSnapshot snapshot = new AuctionSnapshot(users, auctions);
    }
}


