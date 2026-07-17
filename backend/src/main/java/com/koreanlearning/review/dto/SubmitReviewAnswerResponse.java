package com.koreanlearning.review.dto;

public record SubmitReviewAnswerResponse(
        Long itemId,
        Boolean correct,
        String correctAnswer,
        String explanationVi,
        Double updatedMasteryScore
) {
}
