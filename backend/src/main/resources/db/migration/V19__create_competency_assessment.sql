ALTER TABLE skills DROP CONSTRAINT IF EXISTS chk_skills_type;
ALTER TABLE skills ADD CONSTRAINT chk_skills_type CHECK (
    type IN ('HANGEUL', 'VOCABULARY', 'GRAMMAR', 'LISTENING', 'SPEAKING', 'READING', 'WRITING', 'PRONUNCIATION')
);

INSERT INTO skills (code, name_vi, name_ko, description, type, difficulty_level, active)
VALUES
    ('competency_listening', 'Nghe', NULL, 'Năng lực nghe hiểu tổng hợp.', 'LISTENING', 1, TRUE),
    ('competency_speaking', 'Nói', NULL, 'Năng lực nói; chỉ có điểm khi có hoạt động được chấm.', 'SPEAKING', 1, TRUE),
    ('competency_reading', 'Đọc', NULL, 'Năng lực đọc hiểu tổng hợp.', 'READING', 1, TRUE),
    ('competency_writing', 'Viết', NULL, 'Năng lực viết tổng hợp.', 'WRITING', 1, TRUE),
    ('competency_vocabulary', 'Từ vựng', NULL, 'Năng lực từ vựng nền tảng.', 'VOCABULARY', 1, TRUE),
    ('competency_grammar', 'Ngữ pháp', NULL, 'Năng lực ngữ pháp nền tảng.', 'GRAMMAR', 1, TRUE),
    ('competency_pronunciation', 'Phát âm', NULL, 'Năng lực phát âm; cần bài đánh giá riêng để có điểm.', 'PRONUNCIATION', 1, TRUE)
ON CONFLICT (code) DO NOTHING;

ALTER TABLE skill_evidence
    ADD COLUMN evidence_weight DOUBLE PRECISION NOT NULL DEFAULT 1.0;
ALTER TABLE skill_evidence
    ADD CONSTRAINT chk_skill_evidence_weight CHECK (evidence_weight > 0 AND evidence_weight <= 1.0);

ALTER TABLE skill_evidence DROP CONSTRAINT IF EXISTS chk_skill_evidence_source_type;
ALTER TABLE skill_evidence ADD CONSTRAINT chk_skill_evidence_source_type CHECK (
    source_type IN ('QUIZ', 'WRITING', 'AI_TUTOR', 'REVIEW', 'MANUAL', 'LESSON', 'ROADMAP')
);

ALTER TABLE roadmap_questions
    ADD COLUMN skill_tags TEXT NOT NULL DEFAULT '[]';

UPDATE roadmap_questions
SET skill_tags = CASE
    WHEN section = 'LISTENING' THEN '[{"skill":"listening","weight":1.0}]'
    ELSE '[{"skill":"reading","weight":1.0}]'
END;
