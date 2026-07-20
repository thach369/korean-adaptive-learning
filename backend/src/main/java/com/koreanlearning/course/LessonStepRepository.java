package com.koreanlearning.course;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonStepRepository extends JpaRepository<LessonStep, Long> {
    List<LessonStep> findByLessonIdOrderByOrderIndexAsc(Long lessonId);
    Optional<LessonStep> findByIdAndLessonId(Long id, Long lessonId);
    long countByLessonId(Long lessonId);
    long countByLessonIdAndRequiredTrue(Long lessonId);
}
