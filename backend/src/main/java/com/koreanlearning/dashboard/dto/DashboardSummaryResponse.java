package com.koreanlearning.dashboard.dto;

import java.util.List;

public record DashboardSummaryResponse(
        Long userId,
        Integer totalSkillsTracked,
        Double averageMasteryScore,
        Double averageConfidenceScore,
        List<SkillSummaryItem> weakestSkills,
        List<SkillSummaryItem> strongestSkills,
        Long pendingErrorCount,
        Long highSeverityErrorCount,
        Long pendingRecommendationCount,
        List<RecommendationSummaryItem> latestRecommendations,
        List<ErrorSummaryItem> recentErrors
) {
}
