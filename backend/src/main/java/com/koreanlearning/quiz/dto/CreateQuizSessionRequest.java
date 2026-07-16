package com.koreanlearning.quiz.dto;

import com.koreanlearning.quiz.QuizPurpose;
import jakarta.validation.constraints.NotNull;

public record CreateQuizSessionRequest(
        @NotNull
        Long userId,

        QuizPurpose purpose
) {
}
