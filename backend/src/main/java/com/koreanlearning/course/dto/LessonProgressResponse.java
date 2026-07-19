package com.koreanlearning.course.dto;

import com.koreanlearning.course.LessonProgressStatus;
import java.time.LocalDateTime;

public record LessonProgressResponse(
        Long progressId,
        Long lessonId,
        LessonProgressStatus status,
        Integer currentStep,
        Integer correctAnswers,
        Integer totalQuestions,
        Double accuracyPercent,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        LocalDateTime updatedAt
) {
}
