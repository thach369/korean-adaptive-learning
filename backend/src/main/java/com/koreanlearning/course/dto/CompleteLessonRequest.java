package com.koreanlearning.course.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CompleteLessonRequest(
        @NotNull @Min(0) Integer correctAnswers,
        @NotNull @Min(0) Integer totalQuestions
) {
}
