package com.koreanlearning.question.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record AddQuestionSkillRequest(
        @NotNull
        Long skillId,

        @DecimalMin(value = "0.0", inclusive = false)
        Double weight,

        Boolean primarySkill
) {
}
