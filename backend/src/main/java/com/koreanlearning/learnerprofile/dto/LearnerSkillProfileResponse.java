package com.koreanlearning.learnerprofile.dto;

import java.time.LocalDateTime;

public record LearnerSkillProfileResponse(
        Long id,
        Long userId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        Double masteryScore,
        Double confidenceScore,
        Integer attemptCount,
        Integer correctCount,
        LocalDateTime lastPracticedAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
