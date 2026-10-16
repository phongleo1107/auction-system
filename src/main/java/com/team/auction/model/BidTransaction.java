package com.team.auction.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;

/** Ghi nhận một lần đặt giá. */
public class BidTransaction implements Serializable {
  private static final long serialVersionUID = 1L;
  private BigDecimal amount;
  private Instant createdAt;

  /** Trả về số tiền đặt giá. */
  public BigDecimal getAmount() {
    return amount;
  }

  /** Cập nhật số tiền đặt giá. */
  public void setAmount(BigDecimal amount) {
    this.amount = amount;
  }

  /** Trả về thời điểm đặt giá. */
  public Instant getCreatedAt() {
    return createdAt;
  }

  /** Cập nhật thời điểm đặt giá. */
  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}
