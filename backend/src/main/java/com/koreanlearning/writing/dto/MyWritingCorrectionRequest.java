package com.koreanlearning.writing.dto;

import jakarta.validation.constraints.NotBlank;

public record MyWritingCorrectionRequest(
        @NotBlank String text
) {
}
