package com.koreanlearning.lesson.dto;

import java.time.Instant;

public record LessonSkillResponse(
        Long id,
        Long lessonId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        Double weight,
        Boolean primarySkill,
        Instant createdAt
) {
}
