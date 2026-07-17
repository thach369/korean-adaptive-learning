package com.koreanlearning.dashboard.dto;

import java.util.List;

public record TodayPlanResponse(
        Long userId,
        List<RecommendationSummaryItem> items,
        String message
) {
}
