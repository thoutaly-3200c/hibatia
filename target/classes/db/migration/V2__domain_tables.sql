-- CollegeConnect — V2: All Domain Tables
-- ─────────────────────────────────────────────────────

-- ── COMMUNITIES ──────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS communities (
    id           CHAR(36)      NOT NULL,
    name         VARCHAR(100)  NOT NULL,
    slug         VARCHAR(120)  NOT NULL,
    description  TEXT,
    avatar_url   TEXT,
    banner_url   TEXT,
    category     VARCHAR(60),
    visibility   ENUM('PUBLIC','PRIVATE','INVITE_ONLY') NOT NULL DEFAULT 'PUBLIC',
    created_by   CHAR(36)      NOT NULL,
    member_count BIGINT        NOT NULL DEFAULT 0,
    is_active    BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   DATETIME(6)   NOT NULL,
    updated_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_community_slug (slug),
    FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_community_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS community_members (
    community_id CHAR(36)     NOT NULL,
    user_id      CHAR(36)     NOT NULL,
    role         ENUM('ADMIN','MODERATOR','MEMBER') NOT NULL DEFAULT 'MEMBER',
    status       ENUM('ACTIVE','BANNED','PENDING')  NOT NULL DEFAULT 'ACTIVE',
    joined_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (community_id, user_id),
    FOREIGN KEY (community_id) REFERENCES communities(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)      REFERENCES users(id)       ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── TOPICS ───────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS topics (
    id               CHAR(36)     NOT NULL,
    community_id     CHAR(36)     NOT NULL,
    created_by       CHAR(36)     NOT NULL,
    name             VARCHAR(150) NOT NULL,
    slug             VARCHAR(200) NOT NULL,
    description      TEXT,
    cover_url        TEXT,
    difficulty_level VARCHAR(20),
    follower_count   BIGINT       NOT NULL DEFAULT 0,
    module_count     BIGINT       NOT NULL DEFAULT 0,
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_topic_slug (slug),
    FOREIGN KEY (community_id) REFERENCES communities(id),
    FOREIGN KEY (created_by)   REFERENCES users(id),
    INDEX idx_topic_community (community_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS topic_modules (
    id             CHAR(36)     NOT NULL,
    topic_id       CHAR(36)     NOT NULL,
    title          VARCHAR(200) NOT NULL,
    description    TEXT,
    order_index    INT          NOT NULL DEFAULT 0,
    is_free        BOOLEAN      NOT NULL DEFAULT TRUE,
    video_count    BIGINT       NOT NULL DEFAULT 0,
    article_count  BIGINT       NOT NULL DEFAULT 0,
    resource_count BIGINT       NOT NULL DEFAULT 0,
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE CASCADE,
    INDEX idx_module_topic (topic_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS topic_followers (
    id          CHAR(36)    NOT NULL,
    topic_id    CHAR(36)    NOT NULL,
    user_id     CHAR(36)    NOT NULL,
    followed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_topic_follower (topic_id, user_id),
    FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── PROJECTS ──────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS projects (
    id                CHAR(36)     NOT NULL,
    owner_id          CHAR(36)     NOT NULL,
    name              VARCHAR(200) NOT NULL,
    description       TEXT,
    cover_url         TEXT,
    repo_url          TEXT,
    demo_url          TEXT,
    community_id      CHAR(36),
    status            ENUM('ACTIVE','COMPLETED','ARCHIVED','SEEKING_CONTRIBUTORS') NOT NULL DEFAULT 'ACTIVE',
    project_type      ENUM('PERSONAL','RESEARCH','HACKATHON','GRADUATION','OPEN_SOURCE') NOT NULL DEFAULT 'PERSONAL',
    max_contributors  INT,
    contributor_count BIGINT       NOT NULL DEFAULT 0,
    created_at        DATETIME(6)  NOT NULL,
    updated_at        DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (owner_id) REFERENCES users(id),
    INDEX idx_project_community (community_id),
    INDEX idx_project_owner (owner_id),
    INDEX idx_project_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS project_tags (
    project_id CHAR(36)     NOT NULL,
    tag        VARCHAR(100) NOT NULL,
    FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS project_contributors (
    project_id   CHAR(36)     NOT NULL,
    user_id      CHAR(36)     NOT NULL,
    role         ENUM('OWNER','CO_OWNER','CONTRIBUTOR','REVIEWER') NOT NULL DEFAULT 'CONTRIBUTOR',
    contribution VARCHAR(100),
    joined_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (project_id, user_id),
    FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)    REFERENCES users(id)    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS project_milestones (
    id           CHAR(36)     NOT NULL,
    project_id   CHAR(36)     NOT NULL,
    title        VARCHAR(200) NOT NULL,
    description  TEXT,
    due_date     DATETIME(6),
    status       ENUM('PENDING','IN_PROGRESS','COMPLETED','CANCELLED') NOT NULL DEFAULT 'PENDING',
    completed_at DATETIME(6),
    order_index  INT          NOT NULL DEFAULT 0,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    INDEX idx_milestone_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── CONTENT ───────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS posts (
    id            CHAR(36)   NOT NULL,
    author_id     CHAR(36)   NOT NULL,
    content       TEXT       NOT NULL,
    community_id  CHAR(36),
    context_type  ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id    CHAR(36),
    like_count    BIGINT     NOT NULL DEFAULT 0,
    comment_count BIGINT     NOT NULL DEFAULT 0,
    share_count   BIGINT     NOT NULL DEFAULT 0,
    view_count    BIGINT     NOT NULL DEFAULT 0,
    is_pinned     BOOLEAN    NOT NULL DEFAULT FALSE,
    is_deleted    BOOLEAN    NOT NULL DEFAULT FALSE,
    created_at    DATETIME(6) NOT NULL,
    updated_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_post_author   (author_id),
    INDEX idx_post_context  (context_type, context_id),
    INDEX idx_post_community (community_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS post_tags (
    post_id CHAR(36)     NOT NULL,
    tag     VARCHAR(100) NOT NULL,
    FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS post_media_urls (
    post_id CHAR(36) NOT NULL,
    url     TEXT     NOT NULL,
    FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS articles (
    id                 CHAR(36)      NOT NULL,
    author_id          CHAR(36)      NOT NULL,
    title              VARCHAR(255)  NOT NULL,
    cover_image_url    TEXT,
    body               LONGTEXT      NOT NULL,
    read_time_minutes  INT,
    community_id       CHAR(36),
    context_type       ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id         CHAR(36),
    status             ENUM('DRAFT','PUBLISHED','ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    like_count         BIGINT        NOT NULL DEFAULT 0,
    comment_count      BIGINT        NOT NULL DEFAULT 0,
    view_count         BIGINT        NOT NULL DEFAULT 0,
    published_at       DATETIME(6),
    created_at         DATETIME(6)   NOT NULL,
    updated_at         DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_article_author  (author_id),
    INDEX idx_article_context (context_type, context_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS videos (
    id               CHAR(36)     NOT NULL,
    author_id        CHAR(36)     NOT NULL,
    title            VARCHAR(255) NOT NULL,
    description      TEXT,
    video_url        TEXT         NOT NULL,
    thumbnail_url    TEXT,
    duration_seconds INT,
    community_id     CHAR(36),
    context_type     ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id       CHAR(36),
    view_count       BIGINT       NOT NULL DEFAULT 0,
    like_count       BIGINT       NOT NULL DEFAULT 0,
    comment_count    BIGINT       NOT NULL DEFAULT 0,
    is_deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_video_context (context_type, context_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS resources (
    id              CHAR(36)     NOT NULL,
    author_id       CHAR(36)     NOT NULL,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    resource_url    TEXT         NOT NULL,
    file_type       VARCHAR(20),
    file_size_bytes BIGINT,
    community_id    CHAR(36),
    context_type    ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id      CHAR(36),
    status          ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    download_count  BIGINT       NOT NULL DEFAULT 0,
    is_deleted      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_resource_context (context_type, context_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS comments (
    id          CHAR(36)    NOT NULL,
    author_id   CHAR(36)    NOT NULL,
    content     TEXT        NOT NULL,
    parent_type ENUM('POST','ARTICLE','VIDEO','RESOURCE') NOT NULL,
    parent_id   CHAR(36)    NOT NULL,
    reply_to_id CHAR(36),
    like_count  BIGINT      NOT NULL DEFAULT 0,
    is_deleted  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_comment_parent (parent_type, parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS reactions (
    id            CHAR(36)    NOT NULL,
    user_id       CHAR(36)    NOT NULL,
    target_type   ENUM('POST','ARTICLE','VIDEO','RESOURCE','COMMENT') NOT NULL,
    target_id     CHAR(36)    NOT NULL,
    reaction_type ENUM('LIKE','HEART','CLAP','INSIGHTFUL') NOT NULL DEFAULT 'LIKE',
    created_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_reaction (user_id, target_type, target_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_reaction_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── Q&A ───────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS questions (
    id                 CHAR(36)     NOT NULL,
    author_id          CHAR(36)     NOT NULL,
    title              VARCHAR(500) NOT NULL,
    body               TEXT         NOT NULL,
    community_id       CHAR(36),
    context_type       ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id         CHAR(36),
    answer_count       BIGINT       NOT NULL DEFAULT 0,
    view_count         BIGINT       NOT NULL DEFAULT 0,
    vote_score         BIGINT       NOT NULL DEFAULT 0,
    is_answered        BOOLEAN      NOT NULL DEFAULT FALSE,
    is_closed          BOOLEAN      NOT NULL DEFAULT FALSE,
    is_deleted         BOOLEAN      NOT NULL DEFAULT FALSE,
    accepted_answer_id CHAR(36),
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_question_community (community_id),
    INDEX idx_question_context   (context_type, context_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS question_tags (
    question_id CHAR(36)     NOT NULL,
    tag         VARCHAR(100) NOT NULL,
    FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS answers (
    id          CHAR(36)    NOT NULL,
    question_id CHAR(36)    NOT NULL,
    author_id   CHAR(36)    NOT NULL,
    body        TEXT        NOT NULL,
    vote_score  BIGINT      NOT NULL DEFAULT 0,
    is_accepted BOOLEAN     NOT NULL DEFAULT FALSE,
    is_deleted  BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE,
    FOREIGN KEY (author_id)   REFERENCES users(id),
    INDEX idx_answer_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS qa_votes (
    id          CHAR(36)    NOT NULL,
    user_id     CHAR(36)    NOT NULL,
    target_type ENUM('QUESTION','ANSWER') NOT NULL,
    target_id   CHAR(36)    NOT NULL,
    vote_type   ENUM('UP','DOWN')         NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_qa_vote (user_id, target_type, target_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── POLLS ─────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS polls (
    id             CHAR(36)    NOT NULL,
    author_id      CHAR(36)    NOT NULL,
    question       VARCHAR(500) NOT NULL,
    community_id   CHAR(36),
    context_type   ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id     CHAR(36),
    allow_multiple BOOLEAN     NOT NULL DEFAULT FALSE,
    expires_at     DATETIME(6),
    is_closed      BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS poll_options (
    id          CHAR(36)     NOT NULL,
    poll_id     CHAR(36)     NOT NULL,
    option_text VARCHAR(255) NOT NULL,
    vote_count  BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS poll_votes (
    id        CHAR(36)    NOT NULL,
    poll_id   CHAR(36)    NOT NULL,
    option_id CHAR(36)    NOT NULL,
    user_id   CHAR(36)    NOT NULL,
    voted_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_poll_vote (poll_id, user_id, option_id),
    FOREIGN KEY (poll_id)   REFERENCES polls(id)        ON DELETE CASCADE,
    FOREIGN KEY (option_id) REFERENCES poll_options(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)   REFERENCES users(id)        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── EVENTS ────────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS events (
    id             CHAR(36)     NOT NULL,
    organizer_id   CHAR(36)     NOT NULL,
    title          VARCHAR(255) NOT NULL,
    description    TEXT,
    cover_url      TEXT,
    community_id   CHAR(36),
    context_type   ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id     CHAR(36),
    event_type     ENUM('ONLINE','IN_PERSON','HYBRID') NOT NULL DEFAULT 'ONLINE',
    start_time     DATETIME(6)  NOT NULL,
    end_time       DATETIME(6)  NOT NULL,
    location_name  VARCHAR(255),
    meeting_url    TEXT,
    max_attendees  INT,
    attendee_count BIGINT       NOT NULL DEFAULT 0,
    status         ENUM('UPCOMING','LIVE','COMPLETED','CANCELLED') NOT NULL DEFAULT 'UPCOMING',
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (organizer_id) REFERENCES users(id),
    INDEX idx_event_community (community_id),
    INDEX idx_event_start     (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS event_attendees (
    id            CHAR(36)    NOT NULL,
    event_id      CHAR(36)    NOT NULL,
    user_id       CHAR(36)    NOT NULL,
    status        ENUM('GOING','MAYBE','NOT_GOING') NOT NULL DEFAULT 'GOING',
    registered_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_event_attendee (event_id, user_id),
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS announcements (
    id           CHAR(36)     NOT NULL,
    author_id    CHAR(36)     NOT NULL,
    title        VARCHAR(255) NOT NULL,
    body         TEXT         NOT NULL,
    community_id CHAR(36),
    context_type ENUM('GENERAL','TOPIC','PROJECT') NOT NULL DEFAULT 'GENERAL',
    context_id   CHAR(36),
    priority     ENUM('LOW','NORMAL','HIGH','URGENT') NOT NULL DEFAULT 'NORMAL',
    is_pinned    BOOLEAN      NOT NULL DEFAULT FALSE,
    expires_at   DATETIME(6),
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (author_id) REFERENCES users(id),
    INDEX idx_ann_community (community_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ── article_tags, video_tags, resource_tags ────────────────────────────────────
CREATE TABLE IF NOT EXISTS article_tags (
    article_id CHAR(36)     NOT NULL,
    tag        VARCHAR(100) NOT NULL,
    FOREIGN KEY (article_id) REFERENCES articles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS video_tags (
    video_id CHAR(36)     NOT NULL,
    tag      VARCHAR(100) NOT NULL,
    FOREIGN KEY (video_id) REFERENCES videos(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS resource_tags (
    resource_id CHAR(36)     NOT NULL,
    tag         VARCHAR(100) NOT NULL,
    FOREIGN KEY (resource_id) REFERENCES resources(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
