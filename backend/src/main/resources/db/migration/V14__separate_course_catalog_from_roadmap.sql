ALTER TABLE chapters
    ADD COLUMN access_type VARCHAR(20) NOT NULL DEFAULT 'FREE';

ALTER TABLE chapters
    ADD CONSTRAINT chk_chapters_access_type CHECK (access_type IN ('FREE', 'PREMIUM'));

-- Chương 1 là trải nghiệm miễn phí hoàn chỉnh; thứ tự mở bài vẫn do prerequisite_lesson_id kiểm soát.
UPDATE lessons
SET access_type = 'FREE',
    content = CASE code
        WHEN 'topik_1_c1_l2_nationality_job' THEN 'Giới thiệu quốc tịch và nghề nghiệp bằng mẫu câu 저는 ... 사람이에요 và 저는 ...예요/이에요.'
        WHEN 'topik_1_c1_l3_school_class' THEN 'Từ vựng và mẫu câu cơ bản về trường học, lớp học và đồ dùng học tập.'
        WHEN 'topik_1_c1_l4_review' THEN 'Ôn tập chào hỏi, tên, quốc tịch, nghề nghiệp và môi trường học tập.'
        WHEN 'topik_1_c1_mini_test_1' THEN 'Mini Test ngắn tổng kết kiến thức của Chương 1.'
        ELSE content
    END
WHERE code IN (
    'topik_1_c1_l1_greeting',
    'topik_1_c1_l2_nationality_job',
    'topik_1_c1_l3_school_class',
    'topik_1_c1_l4_review',
    'topik_1_c1_mini_test_1'
);

INSERT INTO chapters (course_id, code, title, description, order_index, access_type, active)
SELECT id, 'topik_1_chapter_2', 'Chương 2: Cuộc sống hằng ngày',
       'Thời gian, sinh hoạt và các tình huống quen thuộc trong đời sống.', 2, 'PREMIUM', TRUE
FROM courses WHERE code = 'topik_1_level_1'
ON CONFLICT (code) DO NOTHING;

INSERT INTO chapters (course_id, code, title, description, order_index, access_type, active)
SELECT id, 'topik_1_chapter_3', 'Chương 3: Trường học',
       'Mở rộng vốn từ và mẫu câu dùng trong trường học.', 3, 'PREMIUM', TRUE
FROM courses WHERE code = 'topik_1_level_1'
ON CONFLICT (code) DO NOTHING;
