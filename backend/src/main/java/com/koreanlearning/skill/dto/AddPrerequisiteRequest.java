package com.koreanlearning.skill.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AddPrerequisiteRequest(
        @NotNull
        @Positive
        Long prerequisiteSkillId,

        @DecimalMin(value = "0.0", inclusive = false)
        Double weight
) {
}
