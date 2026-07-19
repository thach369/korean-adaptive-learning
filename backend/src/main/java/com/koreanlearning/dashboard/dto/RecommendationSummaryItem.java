package com.koreanlearning.dashboard.dto;

import com.koreanlearning.recommendation.RecommendationStatus;
import com.koreanlearning.recommendation.RecommendationTargetType;
import com.koreanlearning.recommendation.RecommendationType;
import java.time.LocalDateTime;

public record RecommendationSummaryItem(
        Long recommendationId,
        RecommendationType type,
        RecommendationTargetType targetType,
        Long targetId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        Double priorityScore,
        String reasonText,
        String actionLabel,
        String actionPath,
        Integer estimatedMinutes,
        RecommendationStatus status,
        LocalDateTime createdAt
) {
}
