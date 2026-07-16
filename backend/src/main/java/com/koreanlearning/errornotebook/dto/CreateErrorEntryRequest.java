package com.koreanlearning.errornotebook.dto;

import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateErrorEntryRequest(
        @NotNull
        Long userId,

        Long skillId,

        @NotNull
        ErrorSourceType sourceType,

        Long sourceId,

        @NotBlank
        String originalText,

        String correctedText,

        @NotNull
        ErrorType errorType,

        String explanationVi,

        ErrorSeverity severity
) {
}