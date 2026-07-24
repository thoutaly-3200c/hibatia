-- CollegeConnect — User Service
-- Migration V1: Initial Schema
-- ─────────────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS users (
    id                 CHAR(36)        NOT NULL,
    username           VARCHAR(50)     NOT NULL,
    email              VARCHAR(255)    NOT NULL,
    password_hash      TEXT            NOT NULL,
    full_name          VARCHAR(100)    NOT NULL,
    bio                TEXT,
    avatar_url         TEXT,
    cover_url          TEXT,
    university         VARCHAR(100),
    department         VARCHAR(100),
    github_url         TEXT,
    linkedin_url       TEXT,
    website_url        TEXT,
    role               ENUM('STUDENT','STAFF','ADMIN')   NOT NULL DEFAULT 'STUDENT',
    verification_level ENUM('UNVERIFIED','STUDENT_VERIFIED','GRADUATE','RESEARCHER','PROFESSOR')
                                                          NOT NULL DEFAULT 'UNVERIFIED',
    reputation_score   INT             NOT NULL DEFAULT 0,
    is_active          BOOLEAN         NOT NULL DEFAULT TRUE,
    is_email_verified  BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at         DATETIME(6)     NOT NULL,
    updated_at         DATETIME(6)     NOT NULL,

    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email    (email),
    UNIQUE KEY uk_users_username (username),
    INDEX      idx_users_active  (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


CREATE TABLE IF NOT EXISTS user_skills (
    user_id  CHAR(36)        NOT NULL,
    skill    VARCHAR(100)    NOT NULL,

    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_skills_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS user_verifications (
    id                CHAR(36)    NOT NULL,
    user_id           CHAR(36)    NOT NULL,
    verification_type ENUM('STUDENT','GRADUATE','RESEARCHER','PROFESSOR') NOT NULL,
    document_url      TEXT        NOT NULL,
    status            ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    reviewed_by       CHAR(36),
    reviewed_at       DATETIME(6),
    rejection_reason  TEXT,
    submitted_at      DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    FOREIGN KEY (user_id)     REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (reviewed_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_verif_user_id (user_id),
    INDEX idx_verif_status  (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS user_follows (
    follower_id  CHAR(36)    NOT NULL,
    following_id CHAR(36)    NOT NULL,
    created_at   DATETIME(6) NOT NULL,

    PRIMARY KEY (follower_id, following_id),
    FOREIGN KEY (follower_id)  REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (following_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_follows_follower  (follower_id),
    INDEX idx_follows_following (following_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS user_blocks (
    blocker_id  CHAR(36)    NOT NULL,
    blocked_id  CHAR(36)    NOT NULL,
    created_at  DATETIME(6) NOT NULL,

    PRIMARY KEY (blocker_id, blocked_id),
    FOREIGN KEY (blocker_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (blocked_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
