package com.koreanlearning.roadmap.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SubmitRoadmapAnswerRequest(@NotNull Long questionId, @NotBlank String selectedAnswer) {}
