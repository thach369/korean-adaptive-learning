package com.koreanlearning.question.dto;

import com.koreanlearning.question.QuestionType;
import java.time.Instant;
import java.util.List;

public record QuestionResponse(
        Long id,
        String code,
        String content,
        QuestionType type,
        Integer difficultyLevel,
        String correctAnswer,
        String explanation,
        Boolean active,
        Instant createdAt,
        Instant updatedAt,
        List<QuestionOptionResponse> options
) {
}
