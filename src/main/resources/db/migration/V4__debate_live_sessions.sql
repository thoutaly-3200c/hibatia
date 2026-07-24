-- CollegeConnect — V4: Debate live session support

-- Extend live_sessions.session_type enum
ALTER TABLE live_sessions
    MODIFY session_type ENUM('LECTURE','WORKSHOP','QA_SESSION','LIVE_CODING','STUDY_GROUP','DEBATE')
        NOT NULL DEFAULT 'LECTURE';

-- Extend participant roles
ALTER TABLE live_session_participants
    MODIFY role ENUM('HOST','CO_HOST','MODERATOR','SPEAKER','DEBATER','JUDGE','VIEWER')
        NOT NULL DEFAULT 'VIEWER';

-- Debate session config
CREATE TABLE IF NOT EXISTS debate_sessions (
    session_id              CHAR(36)    NOT NULL,
    status                  ENUM('SETUP','LIVE','PAUSED','ENDED','ABORTED') NOT NULL DEFAULT 'SETUP',
    scoring_method          ENUM('JUDGE_ONLY','AUDIENCE_ONLY','MIXED') NOT NULL DEFAULT 'MIXED',
    audience_voting_enabled BOOLEAN     NOT NULL DEFAULT TRUE,
    reactions_enabled       BOOLEAN     NOT NULL DEFAULT TRUE,
    questions_enabled       BOOLEAN     NOT NULL DEFAULT FALSE,
    current_round_id        CHAR(36),
    started_at              DATETIME(6),
    ended_at                DATETIME(6),
    created_at              DATETIME(6) NOT NULL,
    updated_at              DATETIME(6) NOT NULL,
    PRIMARY KEY (session_id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Teams
CREATE TABLE IF NOT EXISTS debate_teams (
    id          CHAR(36)    NOT NULL,
    session_id  CHAR(36)    NOT NULL,
    team_code   ENUM('A','B') NOT NULL,
    name        VARCHAR(100) NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_debate_team (session_id, team_code),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    INDEX idx_debate_team_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Debaters
CREATE TABLE IF NOT EXISTS debate_debaters (
    id               CHAR(36)    NOT NULL,
    session_id       CHAR(36)    NOT NULL,
    user_id          CHAR(36)    NOT NULL,
    team_code        ENUM('A','B') NOT NULL,
    is_disqualified  BOOLEAN     NOT NULL DEFAULT FALSE,
    disqualified_at  DATETIME(6),
    created_at       DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_debate_debater (session_id, user_id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_debate_debater_session (session_id),
    INDEX idx_debate_debater_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Judges
CREATE TABLE IF NOT EXISTS debate_judges (
    id             CHAR(36)    NOT NULL,
    session_id     CHAR(36)    NOT NULL,
    user_id        CHAR(36)    NOT NULL,
    scoring_method VARCHAR(50),
    created_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_debate_judge (session_id, user_id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_debate_judge_session (session_id),
    INDEX idx_debate_judge_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Rounds
CREATE TABLE IF NOT EXISTS debate_rounds (
    id               CHAR(36)    NOT NULL,
    session_id       CHAR(36)    NOT NULL,
    round_type       ENUM('OPENING','REBUTTAL','CLOSING','Q_AND_A','FREE_FORM') NOT NULL,
    sequence         INT         NOT NULL,
    duration_seconds INT,
    status           ENUM('PENDING','ACTIVE','PAUSED','COMPLETED','SKIPPED') NOT NULL DEFAULT 'PENDING',
    started_at       DATETIME(6),
    ended_at         DATETIME(6),
    created_at       DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    INDEX idx_debate_round_session (session_id),
    INDEX idx_debate_round_sequence (session_id, sequence)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Turns
CREATE TABLE IF NOT EXISTS debate_turns (
    id               CHAR(36)    NOT NULL,
    session_id       CHAR(36)    NOT NULL,
    round_id         CHAR(36)    NOT NULL,
    user_id          CHAR(36)    NOT NULL,
    team_code        ENUM('A','B'),
    order_index      INT         NOT NULL,
    status           ENUM('PENDING','ACTIVE','COMPLETED','SKIPPED','INTERRUPTED') NOT NULL DEFAULT 'PENDING',
    started_at       DATETIME(6),
    ended_at         DATETIME(6),
    extended_seconds INT         NOT NULL DEFAULT 0,
    created_at       DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (round_id)   REFERENCES debate_rounds(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_debate_turn_round (round_id),
    INDEX idx_debate_turn_session (session_id, order_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Votes
CREATE TABLE IF NOT EXISTS debate_votes (
    id          CHAR(36)    NOT NULL,
    session_id  CHAR(36)    NOT NULL,
    user_id     CHAR(36)    NOT NULL,
    team_code   ENUM('A','B') NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_debate_vote (session_id, user_id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_debate_vote_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Scores
CREATE TABLE IF NOT EXISTS debate_scores (
    id          CHAR(36)    NOT NULL,
    session_id  CHAR(36)    NOT NULL,
    judge_id    CHAR(36)    NOT NULL,
    team_code   ENUM('A','B') NOT NULL,
    score       INT         NOT NULL,
    notes       TEXT,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_debate_score (session_id, judge_id, team_code),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (judge_id)  REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_debate_score_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Invites
CREATE TABLE IF NOT EXISTS debate_invites (
    id          CHAR(36)    NOT NULL,
    session_id  CHAR(36)    NOT NULL,
    user_id     CHAR(36)    NOT NULL,
    role        ENUM('DEBATER','JUDGE','AUDIENCE','MODERATOR') NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    accepted_at DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_debate_invite (session_id, user_id),
    FOREIGN KEY (session_id) REFERENCES live_sessions(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_debate_invite_session (session_id),
    INDEX idx_debate_invite_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
