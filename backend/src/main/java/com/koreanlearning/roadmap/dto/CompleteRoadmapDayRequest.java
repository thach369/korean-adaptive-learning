package com.koreanlearning.roadmap.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CompleteRoadmapDayRequest(@NotNull @Min(0) @Max(240) Integer studiedMinutes) {}
