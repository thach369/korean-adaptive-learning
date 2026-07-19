package com.koreanlearning.course;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserLessonProgressRepository extends JpaRepository<UserLessonProgress, Long> {
    Optional<UserLessonProgress> findByUserIdAndLessonId(Long userId, Long lessonId);
    List<UserLessonProgress> findByUserIdAndLesson_Chapter_Course_Id(Long userId, Long courseId);
    boolean existsByUserIdAndLessonIdAndStatus(Long userId, Long lessonId, LessonProgressStatus status);
}
