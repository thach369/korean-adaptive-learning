package com.koreanlearning.errornotebook.dto;

import com.koreanlearning.errornotebook.ErrorStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateErrorStatusRequest(
        @NotNull
        ErrorStatus status
) {
}