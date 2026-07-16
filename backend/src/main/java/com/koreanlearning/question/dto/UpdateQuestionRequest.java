package com.koreanlearning.question.dto;

import com.koreanlearning.question.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateQuestionRequest(
        @NotBlank
        @Size(max = 100)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "code chi duoc chua chu, so, dau gach duoi hoac gach ngang")
        String code,

        @NotBlank
        String content,

        @NotNull
        QuestionType type,

        @NotNull
        @Min(1)
        @Max(5)
        Integer difficultyLevel,

        String correctAnswer,

        String explanation,

        @NotNull
        Boolean active,

        @Valid
        @Size(max = 10)
        List<QuestionOptionRequest> options
) {
}
