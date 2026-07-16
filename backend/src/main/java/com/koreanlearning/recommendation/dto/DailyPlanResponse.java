package com.koreanlearning.recommendation.dto;

import java.util.List;

public record DailyPlanResponse(
        Long userId,
        Integer availableMinutes,
        List<RecommendationResponse> recommendations
) {
}