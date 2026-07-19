package com.koreanlearning.course.dto;

import com.koreanlearning.goal.TopikLevel;

public record LearningLevelResponse(
        boolean selected,
        TopikLevel selectedTopikLevel,
        String displayName
) {
}
