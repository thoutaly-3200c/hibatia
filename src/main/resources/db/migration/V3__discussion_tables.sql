-- CollegeConnect — V3: Discussion / Communication Domain
-- ─────────────────────────────────────────────────────────────────────────────
-- Chatrooms, members, live sessions, and participants.
-- Messages are stored in MongoDB (no MySQL table needed).
-- ─────────────────────────────────────────────────────────────────────────────

-- ── CHATROOMS ─────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS chatrooms (
    id                   CHAR(36)     NOT NULL,
    name                 VARCHAR(150) NOT NULL,
    description          TEXT,
    community_id         CHAR(36),
    context_type         ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id           CHAR(36),
    room_type            ENUM('GROUP','DIRECT','STUDY_GROUP') NOT NULL DEFAULT 'GROUP',
    created_by           CHAR(36)     NOT NULL,
    last_message_preview VARCHAR(200),
    last_message_at      DATETIME(6),
    member_count         BIGINT       NOT NULL DEFAULT 0,
    is_archived          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at           DATETIME(6)  NOT NULL,
    updated_at           DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_chatroom_context   (context_type, context_id),
    INDEX idx_chatroom_community (community_id),
    INDEX idx_chatroom_last_msg  (last_message_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── CHATROOM MEMBERS ──────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS chatroom_members (
    chatroom_id  CHAR(36)    NOT NULL,
    user_id      CHAR(36)    NOT NULL,
    role         ENUM('ADMIN','MODERATOR','MEMBER') NOT NULL DEFAULT 'MEMBER',
    last_read_at DATETIME(6),
    is_muted     BOOLEAN     NOT NULL DEFAULT FALSE,
    joined_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (chatroom_id, user_id),
    FOREIGN KEY (chatroom_id) REFERENCES chatrooms(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)     REFERENCES users(id)     ON DELETE CASCADE,
    INDEX idx_cm_user     (user_id),
    INDEX idx_cm_chatroom (chatroom_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── LIVE SESSIONS ─────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS live_sessions (
    id                  CHAR(36)     NOT NULL,
    host_id             CHAR(36)     NOT NULL,
    title               VARCHAR(200) NOT NULL,
    description         TEXT,
    thumbnail_url       TEXT,
    community_id        CHAR(36),
    context_type        ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id          CHAR(36),
    session_type        ENUM('LECTURE','WORKSHOP','QA_SESSION','LIVE_CODING','STUDY_GROUP')
                            NOT NULL DEFAULT 'LECTURE',
    status              ENUM('SCHEDULED','LIVE','ENDED','CANCELLED')
                            NOT NULL DEFAULT 'SCHEDULED',

    -- Streaming
    stream_channel      VARCHAR(100),
    join_url            TEXT,
    recording_url       TEXT,

    -- Linked chatroom (auto-created on start)
    chatroom_id         CHAR(36),

    -- Scheduling
    scheduled_at        DATETIME(6),
    started_at          DATETIME(6),
    ended_at            DATETIME(6),

    -- Viewer stats
    peak_viewers        INT         NOT NULL DEFAULT 0,
    total_viewers       INT         NOT NULL DEFAULT 0,
    current_viewers     INT         NOT NULL DEFAULT 0,

    -- Settings
    hand_raise_enabled  BOOLEAN     NOT NULL DEFAULT TRUE,
    is_public           BOOLEAN     NOT NULL DEFAULT TRUE,
    max_viewers         INT,

    created_at          DATETIME(6) NOT NULL,
    updated_at          DATETIME(6) NOT NULL,

    PRIMARY KEY (id),
    FOREIGN KEY (host_id) REFERENCES users(id),
    INDEX idx_live_host      (host_id),
    INDEX idx_live_community (community_id),
    INDEX idx_live_context   (context_type, context_id),
    INDEX idx_live_status    (status),
    INDEX idx_live_scheduled (scheduled_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── LIVE SESSION PARTICIPANTS ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS live_session_participants (
    id          CHAR(36)    NOT NULL,
    session_id  CHAR(36)    NOT NULL,
    user_id     CHAR(36)    NOT NULL,
    role        ENUM('HOST','CO_HOST','SPEAKER','VIEWER') NOT NULL DEFAULT 'VIEWER',
    joined_at   DATETIME(6),
    left_at     DATETIME(6),
    hand_raised BOOLEAN     NOT NULL DEFAULT FALSE,
    is_muted    BOOLEAN     NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_session_participant (session_id, user_id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id)         ON DELETE CASCADE,
    INDEX idx_participant_session (session_id),
    INDEX idx_participant_active  (session_id, left_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── MongoDB indexes created automatically by Spring Data ─────────────────────
-- Collections:
--   chat_messages  → compound: { chatroom_id: 1, sent_at: -1 }
--                    compound: { sender_id: 1, sent_at: -1 }
-- (auto-index-creation: true in application.yml handles this)
