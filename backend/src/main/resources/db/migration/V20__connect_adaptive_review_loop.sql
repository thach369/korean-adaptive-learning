ALTER TABLE error_entries
    ADD COLUMN successful_review_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE error_entries
    ADD CONSTRAINT chk_error_entries_successful_review_count CHECK (successful_review_count >= 0);

ALTER TABLE review_sessions
    ADD COLUMN recommendation_id BIGINT;
ALTER TABLE review_sessions
    ADD CONSTRAINT fk_review_sessions_recommendation
        FOREIGN KEY (recommendation_id) REFERENCES recommendations(id) ON DELETE SET NULL;

CREATE INDEX idx_review_sessions_recommendation_id ON review_sessions(recommendation_id);
