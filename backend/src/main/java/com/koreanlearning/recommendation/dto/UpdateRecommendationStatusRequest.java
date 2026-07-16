package com.koreanlearning.recommendation.dto;

import com.koreanlearning.recommendation.RecommendationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateRecommendationStatusRequest(
        @NotNull
        RecommendationStatus status
) {
}