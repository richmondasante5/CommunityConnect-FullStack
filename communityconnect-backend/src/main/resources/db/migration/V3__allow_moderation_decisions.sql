ALTER TABLE announcements
    DROP CONSTRAINT chk_announcements_moderation,
    ADD CONSTRAINT chk_announcements_moderation
        CHECK (moderation_status IN (
            'NOT_CHECKED',
            'AI_APPROVED',
            'MANUALLY_APPROVED',
            'PASSED',
            'FLAGGED',
            'ERROR'
        ));

ALTER TABLE events
    DROP CONSTRAINT chk_events_moderation,
    ADD CONSTRAINT chk_events_moderation
        CHECK (moderation_status IN (
            'NOT_CHECKED',
            'AI_APPROVED',
            'MANUALLY_APPROVED',
            'PASSED',
            'FLAGGED',
            'ERROR'
        ));
