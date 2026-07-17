package com.koreanlearning.dashboard.dto;

import java.time.LocalDateTime;

public record SkillSummaryItem(
        Long skillId,
        String skillCode,
        String skillNameVi,
        Double masteryScore,
        Double confidenceScore,
        Integer attemptCount,
        Integer correctCount,
        LocalDateTime lastPracticedAt
) {
}
