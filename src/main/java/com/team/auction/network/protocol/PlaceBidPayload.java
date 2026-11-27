package com.team.auction.network.protocol;

import java.io.Serializable;
public final class PlaceBidPayload implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String auctionId;
    private final String bidderUsername;
    private final double amount;

    public PlaceBidPayload(String auctionId, String bidderUsername, double amount){
        this.auctionId = auctionId;
        this.bidderUsername = bidderUsername;
        this.amount = amount;
    }

    public String auctionId(){
        return auctionId;
    }

    public String bidderUsername(){
        return bidderUsername;
    }

    public double amount(){
        return amount;
    }
}