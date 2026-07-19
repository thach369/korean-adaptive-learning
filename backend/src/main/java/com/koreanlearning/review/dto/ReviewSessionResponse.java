package com.koreanlearning.review.dto;

import com.koreanlearning.review.ReviewSessionStatus;
import com.koreanlearning.review.ReviewType;
import java.time.LocalDateTime;
import java.util.List;

public record ReviewSessionResponse(
        Long sessionId,
        Long userId,
        ReviewType reviewType,
        ReviewSessionStatus status,
        Integer totalItems,
        Integer correctItems,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        Long recommendationId,
        List<ReviewItemResponse> items
) {
}
