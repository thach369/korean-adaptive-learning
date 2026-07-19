package com.koreanlearning.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateLessonProgressRequest(
        @NotNull @Min(0) @Max(5) Integer currentStep,
        @NotNull @Min(0) Integer correctAnswers,
        @NotNull @Min(0) Integer totalQuestions
) {
}
