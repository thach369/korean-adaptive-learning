package com.koreanlearning.skill.dto;

import com.koreanlearning.skill.SkillType;
import java.time.Instant;

public record SkillResponse(
        Long id,
        String code,
        String nameVi,
        String nameKo,
        String description,
        SkillType type,
        Integer difficultyLevel,
        Boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
