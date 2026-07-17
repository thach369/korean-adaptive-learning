package com.koreanlearning.review.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SubmitReviewAnswerRequest(
        @NotBlank String answer,
        @Min(0) Integer responseTimeSeconds
) {
}
