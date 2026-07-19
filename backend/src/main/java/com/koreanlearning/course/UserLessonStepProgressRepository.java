package com.koreanlearning.course;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLessonStepProgressRepository extends JpaRepository<UserLessonStepProgress, Long> {
    List<UserLessonStepProgress> findByLessonProgressIdOrderByLessonStepOrderIndexAsc(Long lessonProgressId);
    Optional<UserLessonStepProgress> findByLessonProgressIdAndLessonStepId(Long lessonProgressId, Long lessonStepId);
    long countByLessonProgressIdAndCompletedTrueAndLessonStepRequiredTrue(Long lessonProgressId);
}
