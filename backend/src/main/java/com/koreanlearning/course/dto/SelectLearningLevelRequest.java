package com.koreanlearning.course.dto;

import com.koreanlearning.goal.TopikLevel;
import jakarta.validation.constraints.NotNull;

public record SelectLearningLevelRequest(
        @NotNull TopikLevel topikLevel
) {
}
