package com.koreanlearning.review.dto;

import com.koreanlearning.review.ReviewType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record StartReviewRequest(
        ReviewType reviewType,
        @Min(1) @Max(20) Integer limit
) {
}
