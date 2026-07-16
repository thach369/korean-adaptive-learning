INSERT INTO skills (code, name_vi, name_ko, description, type, difficulty_level, active)
VALUES
    ('hangeul_recognition', 'Nhận diện chữ Hangeul', '한글 인식', 'Nhận diện và đọc các ký tự Hangeul cơ bản.', 'HANGEUL', 1, TRUE),
    ('basic_sentence_order', 'Trật tự câu cơ bản', '기본 문장 순서', 'Hiểu trật tự chủ ngữ - bổ ngữ - động từ trong câu tiếng Hàn.', 'GRAMMAR', 1, TRUE),
    ('location_vocabulary', 'Từ vựng địa điểm', '장소 어휘', 'Từ vựng sơ cấp về trường học, nhà, công ty và địa điểm công cộng.', 'VOCABULARY', 1, TRUE),
    ('particle_e_eseo', 'Phân biệt trợ từ 에 và 에서', '에/에서 조사', 'Phân biệt đích đến, thời điểm và nơi diễn ra hành động.', 'GRAMMAR', 2, TRUE),
    ('particle_i_ga', 'Trợ từ chủ ngữ 이/가', '이/가 조사', 'Sử dụng trợ từ chủ ngữ 이/가 trong câu cơ bản.', 'GRAMMAR', 2, TRUE),
    ('particle_eun_neun', 'Trợ từ chủ đề 은/는', '은/는 조사', 'Sử dụng trợ từ chủ đề 은/는 trong câu cơ bản.', 'GRAMMAR', 2, TRUE),
    ('present_tense', 'Thì hiện tại', '현재 시제', 'Chia động từ và tính từ ở thì hiện tại lịch sự.', 'GRAMMAR', 2, TRUE),
    ('past_tense', 'Thì quá khứ', '과거 시제', 'Chia động từ và tính từ ở thì quá khứ lịch sự.', 'GRAMMAR', 3, TRUE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO skill_prerequisites (skill_id, prerequisite_skill_id, weight)
SELECT target.id, prerequisite.id, 1.0
FROM skills target
JOIN skills prerequisite ON prerequisite.code = 'hangeul_recognition'
WHERE target.code IN (
    'basic_sentence_order',
    'location_vocabulary',
    'particle_i_ga',
    'particle_eun_neun',
    'present_tense'
)
ON CONFLICT (skill_id, prerequisite_skill_id) DO NOTHING;

INSERT INTO skill_prerequisites (skill_id, prerequisite_skill_id, weight)
SELECT target.id, prerequisite.id, 1.0
FROM skills target
JOIN skills prerequisite ON prerequisite.code = 'location_vocabulary'
WHERE target.code = 'particle_e_eseo'
ON CONFLICT (skill_id, prerequisite_skill_id) DO NOTHING;

INSERT INTO skill_prerequisites (skill_id, prerequisite_skill_id, weight)
SELECT target.id, prerequisite.id, 1.0
FROM skills target
JOIN skills prerequisite ON prerequisite.code = 'present_tense'
WHERE target.code = 'past_tense'
ON CONFLICT (skill_id, prerequisite_skill_id) DO NOTHING;
