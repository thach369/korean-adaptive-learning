package com.koreanlearning.learnerprofile.dto;

import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.SkillAssessmentStatus;
import java.time.LocalDateTime;

public record CompetencySkillResponse(
        CompetencySkill skill,
        String displayName,
        String category,
        Double score,
        SkillAssessmentStatus status,
        long evidenceCount,
        long correctCount,
        Double confidenceScore,
        LocalDateTime lastPracticedAt
) {
}
