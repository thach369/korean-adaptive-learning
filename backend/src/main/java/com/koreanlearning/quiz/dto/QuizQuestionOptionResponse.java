package com.koreanlearning.quiz.dto;

public record QuizQuestionOptionResponse(
        Long id,
        String label,
        String content,
        Integer orderIndex
) {
}
