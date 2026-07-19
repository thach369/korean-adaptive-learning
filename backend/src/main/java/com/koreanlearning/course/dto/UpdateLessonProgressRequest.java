package com.koreanlearning.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateLessonProgressRequest(
        @NotNull @Min(0) @Max(50) Integer currentStep,
        @NotNull @Min(0) Integer correctAnswers,
        @NotNull @Min(0) Integer totalQuestions,
        Long lessonStepId,
        String responseJson,
        Boolean stepCompleted,
        @Min(0) Integer stepCorrectAnswers,
        @Min(0) Integer stepTotalQuestions
) {
}
