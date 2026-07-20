package com.koreanlearning.learnerprofile.dto;

import com.koreanlearning.learnerprofile.CompetencySkill;
import com.koreanlearning.learnerprofile.SkillAssessmentStatus;
import com.koreanlearning.learnerprofile.SkillDataStatus;
import java.time.LocalDateTime;
import java.util.List;

public record CompetencySkillResponse(
        CompetencySkill skill,
        String displayName,
        String category,
        Double score,
        SkillAssessmentStatus status,
        long evidenceCount,
        long correctCount,
        Double confidenceScore,
        LocalDateTime lastPracticedAt,
        SkillDataStatus dataStatus,
        String dataStatusLabel,
        String categoryLabel,
        List<String> weakTopics,
        List<RelatedSkillRecommendationResponse> relatedRecommendations
) {
}
