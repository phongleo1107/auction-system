package com.team.auction.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.InvalidBidException;

public class Auction extends Entity {
    private static final long serialVersionUID = 1L;

    private Item item;
    private Seller seller;
    private double currentPrice;
    private Bidder currentWinner;
    private LocalDateTime endTime;
    private AuctionStatus status;
    private List<BidTransaction> bidHistory;

    public Auction() {
        super();
        this.status = AuctionStatus.OPEN;
        this.bidHistory = new ArrayList<>();
    }

    public Auction(String id, Item item) {
        this(id, item, null, null);
    }

    public Auction(String id, Item item, Seller seller, LocalDateTime endTime) {
        super(id);
        this.item = item;
        this.seller = seller;
        this.endTime = endTime;
        this.currentPrice = item != null ? item.getStartingPrice() : 0.0;
        this.status = AuctionStatus.OPEN;
        this.bidHistory = new ArrayList<>();
    }

    public Auction(String id, LocalDateTime createdAt, Item item, Seller seller, LocalDateTime endTime) {
        super(id, createdAt);
        this.item = item;
        this.seller = seller;
        this.endTime = endTime;
        this.currentPrice = item != null ? item.getStartingPrice() : 0.0;
        this.status = AuctionStatus.OPEN;
        this.bidHistory = new ArrayList<>();
    }

    /**
     * Ghi nhận giá hợp lệ và cập nhật đồng bộ giá, người thắng cùng lịch sử.
     */
    public synchronized void placeBid(Bidder bidder, double amount)
            throws AuctionClosedException, InvalidBidException {
        if (status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Phiên đấu giá không ở trạng thái RUNNING");
        }
        if (endTime != null && !LocalDateTime.now().isBefore(endTime)) {
            transitionTo(AuctionStatus.FINISHED);
            throw new AuctionClosedException("Phiên đấu giá đã hết thời gian");
        }
        if (bidder == null || bidder.getId() == null || bidder.getId().isBlank()) {
            throw new InvalidBidException("Người đặt giá và mã người đặt giá không được để trống");
        }
        if (!Double.isFinite(currentPrice) || currentPrice < 0.0
                || !Double.isFinite(amount) || amount <= currentPrice) {
            throw new InvalidBidException(
                    "Giá đặt (" + amount + ") phải là số hữu hạn và lớn hơn giá hiện tại (" + currentPrice + ")");
        }

        BidTransaction transaction = new BidTransaction(
                UUID.randomUUID().toString(), id, bidder.getId(), amount, LocalDateTime.now());
        bidHistory.add(transaction);
        currentPrice = amount;
        currentWinner = bidder;
    }

    public synchronized void start() {
        transitionTo(AuctionStatus.RUNNING);
    }

    public synchronized void finish() {
        transitionTo(AuctionStatus.FINISHED);
    }

    public synchronized void markAsPaid() {
        if (currentWinner == null) {
            throw new IllegalStateException("Không thể thanh toán phiên đấu giá chưa có người thắng");
        }
        transitionTo(AuctionStatus.PAID);
    }

    public synchronized void cancel() {
        transitionTo(AuctionStatus.CANCELED);
    }

    private void transitionTo(AuctionStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("Trạng thái phiên đấu giá không được để trống");
        }
        if (status == null) {
            throw new IllegalStateException("Phiên đấu giá chưa có trạng thái hợp lệ");
        }
        if (newStatus == status) {
            return;
        }
        if (newStatus == AuctionStatus.RUNNING
                && endTime != null
                && !LocalDateTime.now().isBefore(endTime)) {
            throw new IllegalStateException("Không thể bắt đầu phiên đấu giá đã hết thời gian");
        }

        boolean validTransition = switch (status) {
            case OPEN -> newStatus == AuctionStatus.RUNNING || newStatus == AuctionStatus.CANCELED;
            case RUNNING -> newStatus == AuctionStatus.FINISHED || newStatus == AuctionStatus.CANCELED;
            case FINISHED -> newStatus == AuctionStatus.PAID;
            case PAID, CANCELED -> false;
        };
        if (!validTransition) {
            throw new IllegalStateException(
                    "Không thể chuyển trạng thái từ " + status + " sang " + newStatus);
        }
        if (newStatus == AuctionStatus.PAID && currentWinner == null) {
            throw new IllegalStateException("Không thể thanh toán phiên đấu giá chưa có người thắng");
        }
        status = newStatus;
    }

    public synchronized Item getItem() {
        return item;
    }

    public synchronized void setItem(Item item) {
        if (status != AuctionStatus.OPEN || !bidHistory.isEmpty()) {
            throw new IllegalStateException("Không thể thay đổi sản phẩm sau khi phiên đấu giá bắt đầu");
        }
        this.item = item;
        this.currentPrice = item != null ? item.getStartingPrice() : 0.0;
    }

    public synchronized Seller getSeller() {
        return seller;
    }

    public synchronized void setSeller(Seller seller) {
        this.seller = seller;
    }

    public synchronized double getCurrentPrice() {
        return currentPrice;
    }

    public synchronized void setCurrentPrice(double currentPrice) {
        if (!Double.isFinite(currentPrice) || currentPrice < 0.0
                || (item != null && currentPrice < item.getStartingPrice())) {
            throw new IllegalArgumentException("Giá hiện tại không hợp lệ");
        }
        this.currentPrice = currentPrice;
    }

    public synchronized Bidder getCurrentWinner() {
        return currentWinner;
    }

    public synchronized void setCurrentWinner(Bidder currentWinner) {
        this.currentWinner = currentWinner;
    }

    public synchronized LocalDateTime getEndTime() {
        return endTime;
    }

    public synchronized void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public synchronized AuctionStatus getStatus() {
        return status;
    }

    public synchronized void setStatus(AuctionStatus status) {
        transitionTo(status);
    }

    public synchronized List<BidTransaction> getBidHistory() {
        return List.copyOf(bidHistory);
    }

    public synchronized void setBidHistory(List<BidTransaction> bidHistory) {
        this.bidHistory = bidHistory == null
                ? new ArrayList<>()
                : new ArrayList<>(List.copyOf(bidHistory));
    }
}
