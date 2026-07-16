package com.koreanlearning.quiz.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubmitQuizAnswerRequest(
        @NotNull
        Long questionId,

        @NotBlank
        String selectedAnswer,

        @Min(0)
        Integer responseTimeSeconds,

        Boolean hintUsed
) {
}
