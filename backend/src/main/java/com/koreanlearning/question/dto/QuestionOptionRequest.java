package com.koreanlearning.question.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record QuestionOptionRequest(
        @NotBlank
        @Size(max = 20)
        String label,

        @NotBlank
        String content,

        @NotNull
        Boolean correct,

        Integer orderIndex
) {
}
