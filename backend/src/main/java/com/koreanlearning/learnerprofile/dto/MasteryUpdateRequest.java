package com.koreanlearning.learnerprofile.dto;

import com.koreanlearning.learnerprofile.EvidenceSourceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MasteryUpdateRequest(
        @NotNull
        Long userId,

        @NotNull
        Long skillId,

        @NotNull
        EvidenceSourceType sourceType,

        Long sourceId,

        @NotNull
        Boolean isCorrect,

        @NotNull
        @Min(1)
        @Max(5)
        Integer difficultyLevel,

        @Min(0)
        Integer responseTimeSeconds,

        Boolean hintUsed,

        Boolean repeatedError
) {
}
