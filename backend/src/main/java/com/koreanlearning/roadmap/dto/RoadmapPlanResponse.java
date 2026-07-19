package com.koreanlearning.roadmap.dto;

import com.koreanlearning.roadmap.RoadmapPlanStatus;
import java.time.LocalDateTime;

public record RoadmapPlanResponse(
        Long id, RoadmapPlanStatus status, Integer currentDay, int completedDays, int totalDays,
        double progressPercent, int totalStudiedMinutes, LocalDateTime startedAt, LocalDateTime completedAt
) {}
