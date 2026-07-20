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

        ErrorSeverity severity,

        Long lessonId,

        Long lessonStepId,

        String skillTags,

        String topicTags
) {
    public CreateErrorEntryRequest(
            Long userId,
            Long skillId,
            ErrorSourceType sourceType,
            Long sourceId,
            String originalText,
            String correctedText,
            ErrorType errorType,
            String explanationVi,
            ErrorSeverity severity
    ) {
        this(userId, skillId, sourceType, sourceId, originalText, correctedText, errorType,
                explanationVi, severity, null, null, null, null);
    }
}
