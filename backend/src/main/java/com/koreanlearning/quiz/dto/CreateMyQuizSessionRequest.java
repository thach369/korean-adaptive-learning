package com.koreanlearning.quiz.dto;

import com.koreanlearning.quiz.QuizPurpose;

public record CreateMyQuizSessionRequest(
        QuizPurpose purpose
) {
}
