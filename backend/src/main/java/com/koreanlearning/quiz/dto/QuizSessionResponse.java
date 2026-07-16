package com.koreanlearning.quiz.dto;

import com.koreanlearning.quiz.QuizPurpose;
import com.koreanlearning.quiz.QuizSessionStatus;
import java.time.LocalDateTime;

public record QuizSessionResponse(
        Long id,
        Long userId,
        QuizPurpose purpose,
        QuizSessionStatus status,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Integer totalItems,
        Integer answeredItems
) {
}
