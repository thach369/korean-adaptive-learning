package com.koreanlearning.lesson;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    Optional<Lesson> findByCode(String code);

    boolean existsByCode(String code);
}
