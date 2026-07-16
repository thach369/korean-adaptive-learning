package com.koreanlearning.skill.dto;

import com.koreanlearning.skill.SkillType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateSkillRequest(
        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "code chỉ được chứa chữ, số, dấu gạch dưới hoặc gạch ngang")
        String code,

        @NotBlank
        @Size(max = 255)
        String nameVi,

        @Size(max = 255)
        String nameKo,

        @Size(max = 2000)
        String description,

        @NotNull
        SkillType type,

        @NotNull
        @Min(1)
        @Max(5)
        Integer difficultyLevel,

        @NotNull
        Boolean active
) {
}
