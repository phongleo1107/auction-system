package com.team.auction.model;

import java.time.Instant;

/** Phiên đấu giá và các mốc thời gian của phiên. */
public class Auction extends Entity {
  private static final long serialVersionUID = 1L;
  private AuctionStatus status = AuctionStatus.OPEN;
  private Instant startTime;
  private Instant endTime;

  /** Trả về trạng thái hiện tại. */
  public AuctionStatus getStatus() {
    return status;
  }

  /** Cập nhật trạng thái phiên. */
  public void setStatus(AuctionStatus status) {
    this.status = status;
  }

  /** Trả về thời điểm bắt đầu. */
  public Instant getStartTime() {
    return startTime;
  }

  /** Cập nhật thời điểm bắt đầu. */
  public void setStartTime(Instant startTime) {
    this.startTime = startTime;
  }

  /** Trả về thời điểm kết thúc. */
  public Instant getEndTime() {
    return endTime;
  }

  /** Cập nhật thời điểm kết thúc. */
  public void setEndTime(Instant endTime) {
    this.endTime = endTime;
  }
}
