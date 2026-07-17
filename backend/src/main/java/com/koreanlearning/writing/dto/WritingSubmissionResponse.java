package com.koreanlearning.writing.dto;

import com.koreanlearning.writing.WritingCorrectionProvider;
import com.koreanlearning.writing.WritingErrorType;
import java.time.LocalDateTime;

public record WritingSubmissionResponse(
        Long id,
        Long userId,
        String originalText,
        String correctedText,
        WritingErrorType errorType,
        Long skillId,
        String skillCode,
        String explanationVi,
        Double confidence,
        WritingCorrectionProvider provider,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
