ALTER TABLE error_entries
    DROP CONSTRAINT IF EXISTS chk_error_entries_source_type;

ALTER TABLE error_entries
    ADD CONSTRAINT chk_error_entries_source_type
        CHECK (source_type IN ('QUIZ', 'WRITING', 'AI_TUTOR', 'REVIEW', 'ROADMAP', 'LESSON', 'MANUAL'));
