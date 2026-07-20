package com.koreanlearning.review.dto;

import com.koreanlearning.question.QuestionType;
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
        QuestionType questionType,
        Boolean audioRequired,
        Boolean answered,
        Boolean correct,
        String explanationVi
) {
}
