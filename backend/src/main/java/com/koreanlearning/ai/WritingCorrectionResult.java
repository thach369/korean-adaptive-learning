package com.koreanlearning.ai;

import com.koreanlearning.writing.WritingCorrectionProvider;
import com.koreanlearning.writing.WritingErrorType;

public record WritingCorrectionResult(
        String correctedText,
        WritingErrorType errorType,
        String skillCode,
        String explanationVi,
        Double confidence,
        WritingCorrectionProvider provider
) {
}
