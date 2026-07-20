package com.koreanlearning.review.dto;

import com.koreanlearning.review.ReviewType;
import com.koreanlearning.review.PracticeSource;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record StartReviewRequest(
        ReviewType reviewType,
        @Min(1) @Max(20) Integer limit,
        Long recommendationId,
        Long errorEntryId,
        PracticeSource source,
        String skillCode,
        Long lessonId,
        String topic
) {
    public StartReviewRequest(ReviewType reviewType, Integer limit) {
        this(reviewType, limit, null, null, null, null, null, null);
    }

    public StartReviewRequest(
            ReviewType reviewType,
            Integer limit,
            Long recommendationId,
            Long errorEntryId
    ) {
        this(reviewType, limit, recommendationId, errorEntryId, null, null, null, null);
    }
}
