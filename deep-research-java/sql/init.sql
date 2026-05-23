-- Deep Research Industry - MySQL 8.0 Schema
-- Init script for multi-agent deep research project

CREATE DATABASE IF NOT EXISTS deep_research
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE deep_research;

-- ============================================================
-- 1. Users
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    email         VARCHAR(100) DEFAULT '' UNIQUE,
    hashed_password VARCHAR(255) NOT NULL,
    created_at    DATETIME     NOT NULL DEFAULT NOW()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 2. Research Sessions
-- ============================================================
CREATE TABLE IF NOT EXISTS sessions (
    id           VARCHAR(50)  PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    query        TEXT         NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'running'
                  COMMENT 'running | completed | failed | cancelled',
    created_at   DATETIME     NOT NULL DEFAULT NOW(),
    completed_at DATETIME     NULL,
    CONSTRAINT fk_sessions_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 3. Knowledge Bases
-- ============================================================
CREATE TABLE IF NOT EXISTS knowledge_bases (
    id             BIGINT       AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    user_id        BIGINT       NOT NULL,
    description    TEXT         NULL,
    document_count INT          NOT NULL DEFAULT 0,
    created_at     DATETIME     NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_kb_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 4. Documents
-- ============================================================
CREATE TABLE IF NOT EXISTS documents (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    kb_id       BIGINT       NOT NULL,
    filename    VARCHAR(255) NOT NULL,
    file_type   VARCHAR(20)  NOT NULL,
    file_size   BIGINT       NOT NULL DEFAULT 0,
    chunk_count INT          NOT NULL DEFAULT 0,
    uploaded_at DATETIME     NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_doc_kb
        FOREIGN KEY (kb_id) REFERENCES knowledge_bases(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 5. Industry Data
-- ============================================================
CREATE TABLE IF NOT EXISTS industry_data (
    id            BIGINT        AUTO_INCREMENT PRIMARY KEY,
    industry_name VARCHAR(100)  NOT NULL,
    data_type     VARCHAR(50)   NOT NULL,
    value         DECIMAL(20,4) NOT NULL DEFAULT 0.0000,
    unit          VARCHAR(20)   NULL,
    year          INT           NULL,
    collected_at  DATETIME      NOT NULL DEFAULT NOW()
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 6. Research Checkpoints (state snapshots for resumable research)
-- ============================================================
CREATE TABLE IF NOT EXISTS research_checkpoints (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    session_id  VARCHAR(50)  NOT NULL,
    phase       VARCHAR(30)  NOT NULL,
    state_json  JSON         NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_checkpoint_session
        FOREIGN KEY (session_id) REFERENCES sessions(id)
        ON DELETE CASCADE,
    INDEX idx_checkpoints_session (session_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
