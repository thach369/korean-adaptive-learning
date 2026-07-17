package com.koreanlearning.recommendation.dto;

import jakarta.validation.constraints.Positive;

public record GenerateMyRecommendationRequest(
        @Positive Integer availableMinutes,
        @Positive Integer limit
) {
}
