-- Run once after upgrade.sql on a copy of an existing MySQL schema.
CREATE TABLE google_link (
  owner_id BIGINT PRIMARY KEY,
  subject VARCHAR(255) NOT NULL UNIQUE,
  email VARCHAR(255) NOT NULL,
  encrypted_refresh VARCHAR(4096) NULL,
  last_sync DATETIME(6) NULL,
  status VARCHAR(255) NULL,
  version BIGINT NULL,
  CONSTRAINT fk_google_owner FOREIGN KEY (owner_id) REFERENCES `user`(id)
);
CREATE TABLE gmail_receipt (
  receipt_id VARCHAR(255) PRIMARY KEY,
  processed_at DATETIME(6) NOT NULL,
  INDEX ix_processed (processed_at)
);
