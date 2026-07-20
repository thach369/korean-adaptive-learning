package com.koreanlearning.writing.dto;

import com.koreanlearning.writing.WritingErrorType;
import com.koreanlearning.writing.WritingAnalysisStatus;

public record WritingCorrectionResponse(
        Long submissionId,
        WritingAnalysisStatus analysisStatus,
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
