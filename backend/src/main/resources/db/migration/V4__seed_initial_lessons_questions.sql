INSERT INTO lessons (code, title, description, content, level, order_index, active)
VALUES
    (
        'lesson_basic_sentence_order',
        'Trat tu cau co ban',
        'Gioi thieu trat tu chu ngu - tan ngu/bo ngu - dong tu trong tieng Han.',
        'Trong tieng Han co ban, dong tu thuong nam o cuoi cau. Hay chu y nhan dien chu ngu, dia diem va hanh dong truoc khi chon tro tu.',
        'BEGINNER',
        1,
        TRUE
    ),
    (
        'lesson_particle_e_eseo',
        'Phan biet tro tu e va eseo',
        'Giai thich cach dung e cho diem den/thoi diem va eseo cho noi dien ra hanh dong.',
        'Dung e khi noi ve diem den hoac thoi diem. Dung eseo khi noi hanh dong dien ra tai mot dia diem, vi du: 학교에서 공부해요.',
        'BEGINNER',
        2,
        TRUE
    )
ON CONFLICT (code) DO NOTHING;

INSERT INTO lesson_skills (lesson_id, skill_id, weight, primary_skill)
SELECT lesson.id, skill.id, 1.0, TRUE
FROM lessons lesson
JOIN skills skill ON skill.code = 'basic_sentence_order'
WHERE lesson.code = 'lesson_basic_sentence_order'
ON CONFLICT (lesson_id, skill_id) DO NOTHING;

INSERT INTO lesson_skills (lesson_id, skill_id, weight, primary_skill)
SELECT lesson.id, skill.id, 1.0, TRUE
FROM lessons lesson
JOIN skills skill ON skill.code = 'particle_e_eseo'
WHERE lesson.code = 'lesson_particle_e_eseo'
ON CONFLICT (lesson_id, skill_id) DO NOTHING;

INSERT INTO lesson_skills (lesson_id, skill_id, weight, primary_skill)
SELECT lesson.id, skill.id, 0.5, FALSE
FROM lessons lesson
JOIN skills skill ON skill.code IN ('location_vocabulary', 'basic_sentence_order')
WHERE lesson.code = 'lesson_particle_e_eseo'
ON CONFLICT (lesson_id, skill_id) DO NOTHING;

INSERT INTO questions (code, content, type, difficulty_level, correct_answer, explanation, active)
VALUES
    (
        'q_basic_order_01',
        'Chon thu tu cau tieng Han co ban dung nhat.',
        'MULTIPLE_CHOICE',
        1,
        'Chu ngu - bo ngu - dong tu',
        'Tieng Han co ban thuong dat dong tu o cuoi cau.',
        TRUE
    ),
    (
        'q_basic_order_02',
        'Dien tu con thieu: 저는 학교에 ____.',
        'FILL_BLANK',
        2,
        '가요',
        'Dong tu 가요 nam o cuoi cau va dien ta hanh dong di den truong.',
        TRUE
    ),
    (
        'q_particle_e_eseo_01',
        'Chon tro tu dung: 저는 학교___ 공부해요.',
        'MULTIPLE_CHOICE',
        2,
        '에서',
        '공부해요 la hanh dong dien ra tai truong, nen dung 에서.',
        TRUE
    ),
    (
        'q_particle_e_eseo_02',
        'Chon tro tu dung: 저는 학교___ 가요.',
        'MULTIPLE_CHOICE',
        2,
        '에',
        '가요 dien ta di den mot dia diem, nen dung 에.',
        TRUE
    ),
    (
        'q_particle_e_eseo_03',
        'Dung hay sai: 저는 도서관에서 책을 읽어요.',
        'TRUE_FALSE',
        2,
        'TRUE',
        '읽어요 la hanh dong doc sach dien ra tai thu vien, nen 에서 la dung.',
        TRUE
    )
ON CONFLICT (code) DO NOTHING;

INSERT INTO question_options (question_id, label, content, correct, order_index)
SELECT q.id, option_data.label, option_data.content, option_data.correct, option_data.order_index
FROM questions q
JOIN (
    VALUES
        ('q_basic_order_01', 'A', 'Chu ngu - bo ngu - dong tu', TRUE, 1),
        ('q_basic_order_01', 'B', 'Dong tu - chu ngu - bo ngu', FALSE, 2),
        ('q_basic_order_01', 'C', 'Bo ngu - dong tu - chu ngu', FALSE, 3),
        ('q_particle_e_eseo_01', 'A', '에', FALSE, 1),
        ('q_particle_e_eseo_01', 'B', '에서', TRUE, 2),
        ('q_particle_e_eseo_02', 'A', '에', TRUE, 1),
        ('q_particle_e_eseo_02', 'B', '에서', FALSE, 2),
        ('q_particle_e_eseo_03', 'A', 'TRUE', TRUE, 1),
        ('q_particle_e_eseo_03', 'B', 'FALSE', FALSE, 2)
) AS option_data(question_code, label, content, correct, order_index)
    ON option_data.question_code = q.code;

INSERT INTO question_skills (question_id, skill_id, weight, primary_skill)
SELECT q.id, s.id, 1.0, TRUE
FROM questions q
JOIN skills s ON s.code = 'basic_sentence_order'
WHERE q.code IN ('q_basic_order_01', 'q_basic_order_02')
ON CONFLICT (question_id, skill_id) DO NOTHING;

INSERT INTO question_skills (question_id, skill_id, weight, primary_skill)
SELECT q.id, s.id, 1.0, TRUE
FROM questions q
JOIN skills s ON s.code = 'particle_e_eseo'
WHERE q.code IN ('q_particle_e_eseo_01', 'q_particle_e_eseo_02', 'q_particle_e_eseo_03')
ON CONFLICT (question_id, skill_id) DO NOTHING;

INSERT INTO question_skills (question_id, skill_id, weight, primary_skill)
SELECT q.id, s.id, 0.5, FALSE
FROM questions q
JOIN skills s ON s.code = 'location_vocabulary'
WHERE q.code IN ('q_particle_e_eseo_01', 'q_particle_e_eseo_02', 'q_particle_e_eseo_03')
ON CONFLICT (question_id, skill_id) DO NOTHING;
