package com.koreanlearning.skill.dto;

import java.time.Instant;

public record SkillPrerequisiteResponse(
        Long id,
        Long skillId,
        Long prerequisiteSkillId,
        String prerequisiteCode,
        String prerequisiteNameVi,
        Double weight,
        Instant createdAt
) {
}
