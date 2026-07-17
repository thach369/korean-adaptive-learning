package com.koreanlearning.writing.dto;

import com.koreanlearning.writing.WritingErrorType;

public record WritingCorrectionResponse(
        Long submissionId,
        String originalText,
        String correctedText,
        WritingErrorType errorType,
        Long skillId,
        String skillCode,
        String explanationVi,
        Double confidence,
        Long errorEntryId
) {
}
