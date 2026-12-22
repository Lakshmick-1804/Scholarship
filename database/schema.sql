-- Run this first in MySQL Workbench (File > Open SQL Script, then the lightning button).
CREATE DATABASE IF NOT EXISTS scholarship_finder_db CHARACTER SET utf8mb4;
USE scholarship_finder_db;

CREATE TABLE IF NOT EXISTS users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name     VARCHAR(100) NOT NULL,
  email         VARCHAR(150) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NULL,           -- BCrypt; NULL for Google-only accounts
  google_sub    VARCHAR(64)  NULL UNIQUE,
  role          VARCHAR(10)  NOT NULL DEFAULT 'STUDENT',
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_users_role CHECK (role IN ('STUDENT','ADMIN'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS scholarships (
  id                        BIGINT AUTO_INCREMENT PRIMARY KEY,
  name                      VARCHAR(150) NOT NULL,
  provider                  VARCHAR(150) NOT NULL,
  description               VARCHAR(2000) NOT NULL,
  amount                    DECIMAL(12,2) NULL,  -- NULL = unavailable
  amount_note               VARCHAR(255) NULL,
  education_level           VARCHAR(20) NOT NULL,
  min_year                  INT NULL,
  max_year                  INT NULL,
  min_class12_pct           DECIMAL(5,2) NULL,
  min_class12_year          INT NULL,
  max_family_income         DECIMAL(12,2) NULL,
  gender                    VARCHAR(10) NULL,    -- NULL = any
  domicile_state            VARCHAR(60) NULL,    -- NULL = any
  requires_indian_citizen   BOOLEAN NOT NULL DEFAULT FALSE,
  requires_regular_fulltime BOOLEAN NOT NULL DEFAULT FALSE,
  other_criteria            VARCHAR(1000) NULL,
  criteria_complete         BOOLEAN NOT NULL DEFAULT FALSE,
  deadline                  DATE NULL,           -- NULL = unavailable
  application_url           VARCHAR(500) NOT NULL,
  source_url                VARCHAR(500) NULL,
  verified_on               DATE NULL,
  created_at                TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at                TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_scholarship UNIQUE (name, provider),
  CONSTRAINT chk_level CHECK (education_level IN ('DIPLOMA','UNDERGRADUATE','POSTGRADUATE')),
  CONSTRAINT chk_pct CHECK (min_class12_pct BETWEEN 0 AND 100),
  CONSTRAINT chk_amount CHECK (amount >= 0),
  CONSTRAINT chk_years CHECK (min_year <= max_year),
  INDEX idx_name (name),
  INDEX idx_deadline (deadline),
  INDEX idx_provider (provider),
  INDEX idx_level (education_level)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS student_profiles (
  id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT NOT NULL UNIQUE,
  education_level    VARCHAR(20) NOT NULL,
  course             VARCHAR(80) NOT NULL,
  year_of_study      INT NOT NULL,
  class12_pct        DECIMAL(5,2) NOT NULL,
  class12_year       INT NOT NULL,
  family_income      DECIMAL(12,2) NOT NULL,
  gender             VARCHAR(10) NULL,
  domicile_state     VARCHAR(60) NULL,
  indian_citizen     BOOLEAN NOT NULL DEFAULT TRUE,
  regular_fulltime   BOOLEAN NOT NULL DEFAULT TRUE,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT chk_profile_level CHECK (education_level IN ('DIPLOMA','UNDERGRADUATE','POSTGRADUATE')),
  CONSTRAINT chk_profile_year CHECK (year_of_study BETWEEN 1 AND 6),
  CONSTRAINT chk_profile_pct CHECK (class12_pct BETWEEN 0 AND 100),
  CONSTRAINT chk_profile_income CHECK (family_income >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS scholarship_courses (
  scholarship_id BIGINT NOT NULL,
  course         VARCHAR(80) NOT NULL,
  PRIMARY KEY (scholarship_id, course),
  FOREIGN KEY (scholarship_id) REFERENCES scholarships(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS saved_scholarships (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id        BIGINT NOT NULL,
  scholarship_id BIGINT NOT NULL,
  saved_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_saved UNIQUE (user_id, scholarship_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (scholarship_id) REFERENCES scholarships(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS scholarship_awards (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id         BIGINT NOT NULL,
  scholarship_id  BIGINT NOT NULL,
  amount_received DECIMAL(12,2) NOT NULL,
  received_date   DATE NULL,
  recorded_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_award UNIQUE (user_id, scholarship_id),
  CONSTRAINT chk_award_amount CHECK (amount_received >= 0),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT,
  FOREIGN KEY (scholarship_id) REFERENCES scholarships(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS password_resets (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  token_hash VARCHAR(64) NOT NULL UNIQUE,   -- SHA-256 of the emailed token
  expires_at DATETIME NOT NULL,
  used_at    DATETIME NULL,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notifications (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id        BIGINT NOT NULL,
  scholarship_id BIGINT NOT NULL,
  deadline       DATE NOT NULL,
  days_before    INT NOT NULL,
  status         VARCHAR(10) NOT NULL,
  sent_at        DATETIME NULL,
  CONSTRAINT uq_notification UNIQUE (user_id, scholarship_id, deadline, days_before),
  CONSTRAINT chk_status CHECK (status IN ('PENDING','SENT','FAILED')),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (scholarship_id) REFERENCES scholarships(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- No foreign key on purpose: history must survive deletion.
CREATE TABLE IF NOT EXISTS audit_logs (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  table_name    VARCHAR(50) NOT NULL,
  record_id     BIGINT NOT NULL,
  action        VARCHAR(10) NOT NULL,
  actor_user_id BIGINT NULL,              -- NULL when changed directly in Workbench
  old_values    JSON NULL,
  new_values    JSON NULL,
  changed_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_audit_record (table_name, record_id)
) ENGINE=InnoDB;

-- Triggers are maintained in database/triggers.sql (run triggers.sql after schema.sql).
