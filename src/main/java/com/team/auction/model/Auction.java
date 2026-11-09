package com.team.auction.model;

import com.team.auction.exception.AuctionClosedException;
import com.team.auction.exception.InvalidBidException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

<<<<<<< HEAD
    public synchronized void placeBid(Bidder bidder, double amount)
        throws InvalidBidException, AuctionClosedException {
=======
    /**
     * Logic đặt giá đồng bộ đa luồng.
     */
    public synchronized void placeBid(Bidder bidder, double amount)
            throws AuctionClosedException, InvalidBidException {
        // 1. Kiểm tra trạng thái phiên đấu giá
>>>>>>> main
        if (this.status != AuctionStatus.RUNNING) {
            throw new AuctionClosedException("Phiên đấu giá không ở trạng thái RUNNING");
        }
        if (amount <= this.currentPrice) {
            throw new InvalidBidException("Giá đặt (" + amount + ") phải lớn hơn giá hiện tại (" + this.currentPrice + ")");
        }
        this.currentPrice = amount;
        this.currentWinner = bidder;

        String transactionId = UUID.randomUUID().toString();
        String bidderId = bidder != null ? bidder.getId() : null;
        BidTransaction transaction = new BidTransaction(transactionId, this.id, bidderId, amount, LocalDateTime.now());

        this.bidHistory.add(transaction);
    }

    public Item getItem() {
        return item;
    }

    public void setItem(Item item) {
        this.item = item;
    }

    public Seller getSeller() {
        return seller;
    }

    public void setSeller(Seller seller) {
        this.seller = seller;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(double currentPrice) {
        this.currentPrice = currentPrice;
    }

    public Bidder getCurrentWinner() {
        return currentWinner;
    }

    public void setCurrentWinner(Bidder currentWinner) {
        this.currentWinner = currentWinner;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public AuctionStatus getStatus() {
        return status;
    }

    public void setStatus(AuctionStatus status) {
        this.status = status;
    }

    public List<BidTransaction> getBidHistory() {
        return bidHistory;
    }

    public void setBidHistory(List<BidTransaction> bidHistory) {
        this.bidHistory = bidHistory;
    }
}