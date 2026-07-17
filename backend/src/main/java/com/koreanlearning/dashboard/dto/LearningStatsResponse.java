package com.koreanlearning.dashboard.dto;

public record LearningStatsResponse(
        Long userId,
        Long totalAttempts,
        Long totalCorrect,
        Double accuracyRate,
        Long totalErrors,
        Long resolvedErrors,
        Long needReviewErrors,
        Long totalRecommendations,
        Long completedRecommendations,
        Long pendingRecommendations
) {
}
