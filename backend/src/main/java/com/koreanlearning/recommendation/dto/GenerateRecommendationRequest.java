package com.koreanlearning.recommendation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GenerateRecommendationRequest(
        @NotNull
        Long userId,

        @Positive
        Integer availableMinutes,

        @Positive
        Integer limit
) {
}