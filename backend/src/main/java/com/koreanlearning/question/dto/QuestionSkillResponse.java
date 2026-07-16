package com.koreanlearning.question.dto;

import java.time.Instant;

public record QuestionSkillResponse(
        Long id,
        Long questionId,
        Long skillId,
        String skillCode,
        String skillNameVi,
        Double weight,
        Boolean primarySkill,
        Instant createdAt
) {
}
