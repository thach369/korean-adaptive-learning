package com.koreanlearning.ai;

import com.koreanlearning.writing.WritingCorrectionProvider;
import com.koreanlearning.writing.WritingErrorType;
import com.koreanlearning.writing.WritingAnalysisStatus;

public record WritingCorrectionResult(
        String correctedText,
        WritingAnalysisStatus analysisStatus,
        WritingErrorType errorType,
        String skillCode,
        String explanationVi,
        Double confidence,
        WritingCorrectionProvider provider
) {
}
