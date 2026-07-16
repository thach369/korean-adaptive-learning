package com.koreanlearning.lesson;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonSkillRepository extends JpaRepository<LessonSkill, Long> {

    List<LessonSkill> findAllByLessonIdOrderByIdAsc(Long lessonId);

    boolean existsByLessonIdAndSkillId(Long lessonId, Long skillId);

    Optional<LessonSkill> findByLessonIdAndSkillId(Long lessonId, Long skillId);
}
