package com.koreanlearning.errornotebook.dto;

import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import java.time.LocalDateTime;

public record ErrorEntryResponse(
        Long id,
        Long userId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        ErrorSourceType sourceType,
        Long sourceId,
        Long lessonId,
        Long lessonStepId,
        String skillTags,
        String topicTags,
        String originalText,
        String correctedText,
        ErrorType errorType,
        String explanationVi,
        ErrorSeverity severity,
        Integer repeatedCount,
        Integer successfulReviewCount,
        Integer requiredSuccessfulReviews,
        ErrorStatus status,
        LocalDateTime firstOccurredAt,
        LocalDateTime lastOccurredAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public ErrorEntryResponse(
            Long id,
            Long userId,
            Long skillId,
            String skillCode,
            String skillNameVi,
            ErrorSourceType sourceType,
            Long sourceId,
            String originalText,
            String correctedText,
            ErrorType errorType,
            String explanationVi,
            ErrorSeverity severity,
            Integer repeatedCount,
            Integer successfulReviewCount,
            Integer requiredSuccessfulReviews,
            ErrorStatus status,
            LocalDateTime firstOccurredAt,
            LocalDateTime lastOccurredAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this(id, userId, skillId, skillCode, skillNameVi, sourceType, sourceId,
                null, null, "[]", "[]", originalText, correctedText, errorType,
                explanationVi, severity, repeatedCount, successfulReviewCount,
                requiredSuccessfulReviews, status, firstOccurredAt, lastOccurredAt,
                createdAt, updatedAt);
    }
}
