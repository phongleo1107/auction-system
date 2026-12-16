-- =============================================================================
-- Online Auction System - MySQL 8.x Schema Initialization
-- Khởi tạo cơ sở dữ liệu và 5 bảng cốt lõi:
--   1. users            : Tài khoản, vai trò, trạng thái, ví số dư và doanh thu
--   2. items            : Sản phẩm đấu giá (cột chung + attributes JSON + image_url)
--   3. auctions         : Phiên đấu giá, giá hiện tại, bước giá, khung thời gian
--   4. bid_transactions : Lịch sử các lượt đặt giá (VALID / OUTBID / REJECTED)
--   5. auto_bids        : Cấu hình đặt giá tự động (max_amount + step tùy chọn)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS auction_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE auction_db;

CREATE TABLE IF NOT EXISTS users (
  id VARCHAR(64) NOT NULL,
  username VARCHAR(64) NOT NULL,
  password_hash VARCHAR(128) NOT NULL,
  password_salt VARCHAR(64) NOT NULL,
  email VARCHAR(128) NOT NULL,
  full_name VARCHAR(128) NOT NULL,
  role VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
  status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
  balance DECIMAL(18, 2) NOT NULL DEFAULT 0.00,
  revenue DECIMAL(18, 2) NOT NULL DEFAULT 0.00,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_username (username),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_role_status (role, status),
  KEY idx_users_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS items (
  id VARCHAR(64) NOT NULL,
  seller_id VARCHAR(64) NOT NULL,
  name VARCHAR(255) NOT NULL,
  description TEXT NOT NULL,
  starting_price DECIMAL(18, 2) NOT NULL,
  category VARCHAR(32) NOT NULL DEFAULT 'OTHER',
  item_condition VARCHAR(32) NOT NULL DEFAULT 'USED',
  image_url MEDIUMTEXT NULL,
  attributes JSON NULL,
  attributes_json JSON NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_items_seller_created (seller_id, created_at),
  KEY idx_items_category (category),
  CONSTRAINT fk_items_seller FOREIGN KEY (seller_id) REFERENCES users (id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS auctions (
  id VARCHAR(64) NOT NULL,
  item_id VARCHAR(64) NOT NULL,
  seller_id VARCHAR(64) NOT NULL,
  starting_price DECIMAL(18, 2) NOT NULL,
  current_price DECIMAL(18, 2) NOT NULL,
  min_bid_step DECIMAL(18, 2) NOT NULL,
  current_winner_id VARCHAR(64) NULL,
  total_bids INT NOT NULL DEFAULT 0,
  start_time DATETIME(3) NOT NULL,
  end_time DATETIME(3) NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_auctions_seller_created (seller_id, created_at),
  KEY idx_auctions_status_endtime (status, end_time),
  KEY idx_auctions_item (item_id),
  CONSTRAINT fk_auctions_item FOREIGN KEY (item_id) REFERENCES items (id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_auctions_seller FOREIGN KEY (seller_id) REFERENCES users (id)
    ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_auctions_winner FOREIGN KEY (current_winner_id) REFERENCES users (id)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS bid_transactions (
  id VARCHAR(64) NOT NULL,
  auction_id VARCHAR(64) NOT NULL,
  bidder_id VARCHAR(64) NOT NULL,
  amount DECIMAL(18, 2) NOT NULL,
  bid_time DATETIME(3) NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'VALID',
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_bids_auction_time (auction_id, bid_time, created_at),
  KEY idx_bids_bidder (bidder_id),
  CONSTRAINT fk_bids_auction FOREIGN KEY (auction_id) REFERENCES auctions (id)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_bids_bidder FOREIGN KEY (bidder_id) REFERENCES users (id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS auto_bids (
  id VARCHAR(64) NOT NULL,
  auction_id VARCHAR(64) NOT NULL,
  bidder_id VARCHAR(64) NOT NULL,
  max_amount DECIMAL(18, 2) NOT NULL,
  step DECIMAL(18, 2) NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_auto_bids_auction_bidder (auction_id, bidder_id),
  KEY idx_auto_bids_auction_active (auction_id, active, created_at),
  KEY idx_auto_bids_bidder (bidder_id),
  CONSTRAINT fk_auto_bids_auction FOREIGN KEY (auction_id) REFERENCES auctions (id)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_auto_bids_bidder FOREIGN KEY (bidder_id) REFERENCES users (id)
    ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
