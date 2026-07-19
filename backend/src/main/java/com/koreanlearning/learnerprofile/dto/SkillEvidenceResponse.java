package com.koreanlearning.learnerprofile.dto;

import com.koreanlearning.learnerprofile.EvidenceSourceType;
import java.time.LocalDateTime;

public record SkillEvidenceResponse(
        Long id,
        Long userId,
        Long skillId,
        String skillCode,
        EvidenceSourceType sourceType,
        Long sourceId,
        Boolean isCorrect,
        Integer difficultyLevel,
        Integer responseTimeSeconds,
        Boolean hintUsed,
        Boolean repeatedError,
        Double evidenceScore,
        Double masteryBefore,
        Double masteryAfter,
        Double confidenceBefore,
        Double confidenceAfter,
        Double evidenceWeight,
        LocalDateTime createdAt
) {
}
