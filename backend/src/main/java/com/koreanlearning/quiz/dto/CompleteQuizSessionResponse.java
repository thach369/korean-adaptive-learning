package com.koreanlearning.quiz.dto;

import com.koreanlearning.quiz.QuizSessionStatus;
import java.time.LocalDateTime;

public record CompleteQuizSessionResponse(
        Long sessionId,
        QuizSessionStatus status,
        LocalDateTime completedAt,
        Integer totalItems,
        Integer answeredItems
) {
}
