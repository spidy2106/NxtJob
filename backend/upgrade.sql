-- For a copy of the ORIGINAL MySQL schema only. Run once after review.
-- Check for duplicate addresses and nulls first. Resolve them before the ALTER.
SELECT LOWER(TRIM(email)), COUNT(*) FROM `user`
GROUP BY LOWER(TRIM(email)) HAVING COUNT(*) > 1 OR LOWER(TRIM(email)) IS NULL;
ALTER TABLE `user` ADD COLUMN password_hash VARCHAR(255) NULL,
  MODIFY email VARCHAR(255) NOT NULL, ADD CONSTRAINT uq_account_email UNIQUE(email);
CREATE TABLE job_match (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  owner_id BIGINT NOT NULL,
  job_id VARCHAR(255) NOT NULL,
  score INT NOT NULL,
  saved BIT NOT NULL DEFAULT 0,
  matched_at DATETIME(6) NOT NULL,
  CONSTRAINT uq_user_job UNIQUE(owner_id,job_id),
  CONSTRAINT fk_match_user FOREIGN KEY(owner_id) REFERENCES `user`(id),
  CONSTRAINT fk_match_job FOREIGN KEY(job_id) REFERENCES job(job_id),
  INDEX ix_feed(owner_id,matched_at)
);
