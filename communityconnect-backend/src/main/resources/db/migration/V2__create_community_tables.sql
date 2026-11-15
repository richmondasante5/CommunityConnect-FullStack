-- V2: Create CommunityConnect domain tables
-- PostgreSQL / Flyway

CREATE TABLE announcements
(
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title             VARCHAR(200)             NOT NULL,
    description       TEXT                     NOT NULL,
    created_by        BIGINT                   NOT NULL,
    status            VARCHAR(20)              NOT NULL DEFAULT 'PENDING_REVIEW',
    moderation_status VARCHAR(20)              NOT NULL DEFAULT 'NOT_CHECKED',
    reviewed_by       BIGINT,
    reviewed_at       TIMESTAMP WITH TIME ZONE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_announcements_author
        FOREIGN KEY (created_by) REFERENCES users (id),

    CONSTRAINT fk_announcements_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES users (id),

    CONSTRAINT chk_announcements_status
        CHECK (status IN ('PENDING_REVIEW', 'PUBLISHED', 'REJECTED')),

    CONSTRAINT chk_announcements_moderation
        CHECK (moderation_status IN ('NOT_CHECKED', 'PASSED', 'FLAGGED', 'ERROR')),

    CONSTRAINT chk_announcements_review
        CHECK (
            (reviewed_by IS NULL AND reviewed_at IS NULL)
                OR (reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
            ),

    CONSTRAINT chk_announcements_content
        CHECK (
            LENGTH(TRIM(title)) > 0
                AND LENGTH(TRIM(description)) > 0
            )
);

CREATE TABLE events
(
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title             VARCHAR(200)             NOT NULL,
    description       TEXT                     NOT NULL,
    event_location    VARCHAR(255)             NOT NULL,
    starts_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    ends_at           TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by        BIGINT                   NOT NULL,
    status            VARCHAR(20)              NOT NULL DEFAULT 'PENDING_REVIEW',
    moderation_status VARCHAR(20)              NOT NULL DEFAULT 'NOT_CHECKED',
    reviewed_by       BIGINT,
    reviewed_at       TIMESTAMP WITH TIME ZONE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_events_organizer
        FOREIGN KEY (created_by) REFERENCES users (id),

    CONSTRAINT fk_events_reviewer
        FOREIGN KEY (reviewed_by) REFERENCES users (id),

    CONSTRAINT chk_events_dates
        CHECK (ends_at > starts_at),

    CONSTRAINT chk_events_status
        CHECK (status IN ('PENDING_REVIEW', 'PUBLISHED', 'REJECTED')),

    CONSTRAINT chk_events_moderation
        CHECK (moderation_status IN ('NOT_CHECKED', 'PASSED', 'FLAGGED', 'ERROR')),

    CONSTRAINT chk_events_review
        CHECK (
            (reviewed_by IS NULL AND reviewed_at IS NULL)
                OR (reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL)
            ),

    CONSTRAINT chk_events_content
        CHECK (
            LENGTH(TRIM(title)) > 0
                AND LENGTH(TRIM(description)) > 0
                AND LENGTH(TRIM(event_location)) > 0
            )
);

CREATE TABLE contacts
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title        VARCHAR(200)             NOT NULL,
    description  TEXT                     NOT NULL,
    contact_name VARCHAR(150)             NOT NULL,
    phone_number VARCHAR(20),
    email        VARCHAR(255),
    address      VARCHAR(255),
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_contacts_content
        CHECK (
            LENGTH(TRIM(title)) > 0
                AND LENGTH(TRIM(description)) > 0
                AND LENGTH(TRIM(contact_name)) > 0
            )
);

CREATE TABLE waste_schedules
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title           VARCHAR(200)             NOT NULL,
    description     TEXT                     NOT NULL,
    collection_date DATE                     NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_waste_schedules_content
        CHECK (
            LENGTH(TRIM(title)) > 0
                AND LENGTH(TRIM(description)) > 0
            )
);

-- Indexes supporting common API queries

CREATE INDEX idx_announcements_status_created
    ON announcements (status, created_at DESC);

CREATE INDEX idx_announcements_created_by
    ON announcements (created_by);

CREATE INDEX idx_announcements_reviewed_by
    ON announcements (reviewed_by);

CREATE INDEX idx_events_status_starts
    ON events (status, starts_at);

CREATE INDEX idx_events_created_by
    ON events (created_by);

CREATE INDEX idx_events_reviewed_by
    ON events (reviewed_by);

CREATE INDEX idx_waste_schedules_collection_date
    ON waste_schedules (collection_date);
