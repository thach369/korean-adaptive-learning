package com.koreanlearning.lesson.dto;

import java.time.Instant;

public record LessonResponse(
        Long id,
        String code,
        String title,
        String description,
        String content,
        String level,
        Integer orderIndex,
        Boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
