package com.koreanlearning.recommendation.dto;

import com.koreanlearning.recommendation.RecommendationStatus;
import com.koreanlearning.recommendation.RecommendationTargetType;
import com.koreanlearning.recommendation.RecommendationType;
import java.time.LocalDateTime;

public record RecommendationResponse(
        Long id,
        Long userId,
        RecommendationType type,
        RecommendationTargetType targetType,
        Long targetId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        Double priorityScore,
        Double weaknessScore,
        Double forgettingRisk,
        Double goalRelevance,
        Double prerequisiteImportance,
        Double timeFit,
        Double recentPracticePenalty,
        String reasonText,
        String actionLabel,
        String actionPath,
        Integer estimatedMinutes,
        RecommendationStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
