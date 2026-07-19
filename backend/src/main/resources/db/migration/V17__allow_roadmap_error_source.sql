ALTER TABLE error_entries
    DROP CONSTRAINT IF EXISTS chk_error_entries_source_type;

ALTER TABLE error_entries
    ADD CONSTRAINT chk_error_entries_source_type
        CHECK (source_type IN ('QUIZ', 'WRITING', 'AI_TUTOR', 'REVIEW', 'ROADMAP', 'MANUAL'));

ALTER TABLE error_entries
    DROP CONSTRAINT IF EXISTS chk_error_entries_error_type;

ALTER TABLE error_entries
    ADD CONSTRAINT chk_error_entries_error_type
        CHECK (error_type IN (
            'PARTICLE_ERROR', 'VOCABULARY_ERROR', 'GRAMMAR_ERROR', 'WORD_ORDER_ERROR',
            'TENSE_ERROR', 'HONORIFIC_ERROR', 'SPELLING_ERROR', 'LISTENING_ERROR',
            'READING_ERROR', 'UNKNOWN'
        ));
