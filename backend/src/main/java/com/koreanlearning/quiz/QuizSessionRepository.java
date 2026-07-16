package com.koreanlearning.quiz;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSessionRepository extends JpaRepository<QuizSession, Long> {

    List<QuizSession> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<QuizSession> findByUserId(Long userId);
}
