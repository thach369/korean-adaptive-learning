package com.koreanlearning.review.dto;

import java.util.List;

public record ReviewItemResponse(
        Long itemId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        Long questionId,
        Long errorEntryId,
        String promptText,
        List<ReviewOptionResponse> options,
        Boolean answered,
        Boolean correct,
        String explanationVi
) {
}
