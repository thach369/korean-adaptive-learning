package com.koreanlearning.roadmap.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SubmitMiniTestRequest(
        @NotEmpty List<@Valid SubmitRoadmapAnswerRequest> answers,
        @NotNull @Min(0) @Max(240) Integer studiedMinutes
) {}
