package com.koreanlearning.dashboard.dto;

import com.koreanlearning.errornotebook.ErrorSeverity;
import com.koreanlearning.errornotebook.ErrorStatus;
import com.koreanlearning.errornotebook.ErrorType;
import java.time.LocalDateTime;

public record ErrorSummaryItem(
        Long errorId,
        Long skillId,
        String skillCode,
        ErrorType errorType,
        ErrorSeverity severity,
        Integer repeatedCount,
        ErrorStatus status,
        String originalText,
        String correctedText,
        String explanationVi,
        LocalDateTime lastOccurredAt
) {
}
