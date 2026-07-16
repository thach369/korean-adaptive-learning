package com.koreanlearning.quiz.dto;

import com.koreanlearning.question.QuestionType;
import java.util.List;

public record NextQuestionResponse(
        Long sessionId,
        Long questionId,
        String content,
        QuestionType type,
        Integer difficultyLevel,
        List<QuizQuestionOptionResponse> options
) {
}
