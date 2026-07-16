package com.koreanlearning.quiz.dto;

import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import java.util.List;

public record QuizAnswerResultResponse(
        Long sessionId,
        Long questionId,
        Boolean correct,
        String correctAnswer,
        String explanation,
        List<LearnerSkillProfileResponse> updatedProfiles,
        String message
) {
}
