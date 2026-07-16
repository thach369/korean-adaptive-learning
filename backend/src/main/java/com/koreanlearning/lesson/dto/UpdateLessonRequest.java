package com.koreanlearning.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateLessonRequest(
        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "code chi duoc chua chu, so, dau gach duoi hoac gach ngang")
        String code,

        @NotBlank
        @Size(max = 255)
        String title,

        @Size(max = 2000)
        String description,

        String content,

        @NotBlank
        @Size(max = 50)
        String level,

        Integer orderIndex,

        @NotNull
        Boolean active
) {
}
