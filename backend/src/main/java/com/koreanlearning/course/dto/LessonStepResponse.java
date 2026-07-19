package com.koreanlearning.course.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.koreanlearning.course.LessonStepType;

public record LessonStepResponse(
        Long id,
        String code,
        LessonStepType type,
        String title,
        Integer orderIndex,
        Boolean required,
        JsonNode skillTags,
        JsonNode content
) {
}
