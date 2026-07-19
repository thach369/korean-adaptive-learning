package com.koreanlearning.course.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;

public record LessonStepProgressResponse(
        Long id,
        Long lessonStepId,
        Boolean completed,
        Integer correctAnswers,
        Integer totalQuestions,
        JsonNode response,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        LocalDateTime updatedAt
) {
}
