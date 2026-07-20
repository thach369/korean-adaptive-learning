ALTER TABLE error_entries
    ADD COLUMN lesson_id BIGINT,
    ADD COLUMN lesson_step_id BIGINT,
    ADD COLUMN skill_tags TEXT NOT NULL DEFAULT '[]',
    ADD COLUMN topic_tags TEXT NOT NULL DEFAULT '[]';

ALTER TABLE error_entries
    ADD CONSTRAINT fk_error_entries_lesson
        FOREIGN KEY (lesson_id) REFERENCES lessons(id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_error_entries_lesson_step
        FOREIGN KEY (lesson_step_id) REFERENCES lesson_steps(id) ON DELETE SET NULL;

UPDATE error_entries
SET lesson_id = source_id
WHERE source_type = 'LESSON'
  AND source_id IS NOT NULL
  AND EXISTS (SELECT 1 FROM lessons WHERE lessons.id = error_entries.source_id);

CREATE INDEX idx_error_entries_lesson ON error_entries(lesson_id);
CREATE INDEX idx_error_entries_lesson_step ON error_entries(lesson_step_id);
