package com.koreanlearning.quiz;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizSessionItemRepository extends JpaRepository<QuizSessionItem, Long> {

    List<QuizSessionItem> findBySessionIdOrderByIdAsc(Long sessionId);

    Optional<QuizSessionItem> findBySessionIdAndQuestionId(Long sessionId, Long questionId);

    boolean existsBySessionIdAndQuestionId(Long sessionId, Long questionId);

    @Query("select item.question.id from QuizSessionItem item where item.session.id = :sessionId")
    List<Long> findQuestionIdsBySessionId(@Param("sessionId") Long sessionId);
}
