package com.koreanlearning.writing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record WritingCorrectionRequest(
        @NotNull @Positive Long userId,
        @NotBlank String text
) {
}
