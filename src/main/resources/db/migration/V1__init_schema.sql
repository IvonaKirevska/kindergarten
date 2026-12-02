-- V1__init_schema.sql
-- Kindergarten daily-tracking app: core schema (PostgreSQL 14+)
-- Conventions: UUID ids, timestamptz everywhere (stored in UTC), audit columns on entries.
-- Photos are intentionally left for a later migration (V2+).

-- ============================================================
-- Tenancy root
-- ============================================================
CREATE TABLE kindergarten (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ============================================================
-- Users and auth
-- ============================================================
CREATE TABLE app_user (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    email            TEXT        NOT NULL,
    password_hash    TEXT,                      -- NULL until the invite is accepted
    full_name        TEXT        NOT NULL,
    role             TEXT        NOT NULL CHECK (role IN ('ADMIN', 'TEACHER', 'PARENT')),
    status           TEXT        NOT NULL DEFAULT 'INVITED'
                                 CHECK (status IN ('INVITED', 'ACTIVE', 'DISABLED')),
    privacy_accepted_at TIMESTAMPTZ,            -- consent recorded at invite acceptance
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX ux_app_user_email ON app_user (lower(email));
CREATE INDEX ix_app_user_kindergarten ON app_user (kindergarten_id);

-- Invite links: store only a hash of the token, never the token itself
CREATE TABLE invite_token (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash  TEXT        NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Refresh tokens: hashed, rotated on every use
CREATE TABLE refresh_token (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash  TEXT        NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_token_user ON refresh_token (user_id);

-- ============================================================
-- Classes, children, relationships
-- ============================================================
CREATE TABLE class_group (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    name             TEXT        NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (kindergarten_id, name)
);

CREATE TABLE teacher_class (
    teacher_id      UUID NOT NULL REFERENCES app_user(id)    ON DELETE CASCADE,
    class_group_id  UUID NOT NULL REFERENCES class_group(id) ON DELETE CASCADE,
    PRIMARY KEY (teacher_id, class_group_id)
);
CREATE INDEX ix_teacher_class_group ON teacher_class (class_group_id);

CREATE TABLE child (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    class_group_id   UUID        REFERENCES class_group(id) ON DELETE SET NULL,
    first_name       TEXT        NOT NULL,
    last_name        TEXT        NOT NULL,
    birth_date       DATE,
    photo_consent    BOOLEAN     NOT NULL DEFAULT FALSE,
    left_at          DATE,                      -- used for the retention policy
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_child_kindergarten ON child (kindergarten_id);
CREATE INDEX ix_child_class ON child (class_group_id);

-- Many-to-many: a parent can have several children, a child can have several parents
CREATE TABLE parent_child (
    parent_id     UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    child_id      UUID NOT NULL REFERENCES child(id)    ON DELETE CASCADE,
    relationship  TEXT,                          -- e.g. mother, father, guardian
    PRIMARY KEY (parent_id, child_id)
);
CREATE INDEX ix_parent_child_child ON parent_child (child_id);

-- ============================================================
-- Daily entries
-- ============================================================
CREATE TABLE meal_entry (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    child_id         UUID        NOT NULL REFERENCES child(id) ON DELETE CASCADE,
    eaten_at         TIMESTAMPTZ NOT NULL,
    meal_type        TEXT        NOT NULL
                                 CHECK (meal_type IN ('BREAKFAST', 'SNACK', 'LUNCH', 'AFTERNOON_SNACK')),
    amount_eaten     TEXT        NOT NULL
                                 CHECK (amount_eaten IN ('ALL', 'MOST', 'SOME', 'NONE')),
    note             TEXT,
    created_by       UUID        REFERENCES app_user(id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_meal_child_time ON meal_entry (child_id, eaten_at DESC);

-- Duration is NOT stored: compute it from start_time / end_time in queries.
-- end_time IS NULL means the child is still sleeping.
CREATE TABLE sleep_entry (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    child_id         UUID        NOT NULL REFERENCES child(id) ON DELETE CASCADE,
    start_time       TIMESTAMPTZ NOT NULL,
    end_time         TIMESTAMPTZ,
    note             TEXT,
    created_by       UUID        REFERENCES app_user(id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_sleep_end_after_start CHECK (end_time IS NULL OR end_time > start_time)
);
CREATE INDEX ix_sleep_child_time ON sleep_entry (child_id, start_time DESC);
-- A child can only have one nap in progress at a time
CREATE UNIQUE INDEX ux_sleep_one_open_per_child ON sleep_entry (child_id) WHERE end_time IS NULL;

CREATE TABLE daily_note (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    child_id         UUID        NOT NULL REFERENCES child(id) ON DELETE CASCADE,
    note_date        DATE        NOT NULL,
    mood             TEXT        CHECK (mood IN ('HAPPY', 'CALM', 'TIRED', 'SAD', 'UPSET')),
    text             TEXT,
    created_by       UUID        REFERENCES app_user(id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_daily_note_child_date ON daily_note (child_id, note_date DESC);

-- ============================================================
-- Messaging (one conversation per child, shared by linked parents and class teachers)
-- ============================================================
CREATE TABLE conversation (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    kindergarten_id  UUID        NOT NULL REFERENCES kindergarten(id) ON DELETE CASCADE,
    child_id         UUID        NOT NULL UNIQUE REFERENCES child(id) ON DELETE CASCADE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Messages are never edited or deleted by users (accountability)
CREATE TABLE message (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id  UUID        NOT NULL REFERENCES conversation(id) ON DELETE CASCADE,
    sender_id        UUID        REFERENCES app_user(id) ON DELETE SET NULL,
    body             TEXT        NOT NULL,
    sent_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_message_conversation_time ON message (conversation_id, sent_at DESC);

-- Per-user read tracking (needed because several people share one conversation)
CREATE TABLE message_read (
    message_id  UUID        NOT NULL REFERENCES message(id) ON DELETE CASCADE,
    user_id     UUID        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    read_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (message_id, user_id)
);

-- ============================================================
-- Web Push (PWA)
-- ============================================================
CREATE TABLE push_subscription (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    endpoint    TEXT        NOT NULL UNIQUE,
    p256dh      TEXT        NOT NULL,
    auth        TEXT        NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_push_subscription_user ON push_subscription (user_id);

-- Per-category notification toggles
CREATE TABLE notification_preference (
    user_id      UUID    PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    nap_ended    BOOLEAN NOT NULL DEFAULT TRUE,
    new_message  BOOLEAN NOT NULL DEFAULT TRUE,
    new_note     BOOLEAN NOT NULL DEFAULT TRUE,
    new_photo    BOOLEAN NOT NULL DEFAULT TRUE
);
