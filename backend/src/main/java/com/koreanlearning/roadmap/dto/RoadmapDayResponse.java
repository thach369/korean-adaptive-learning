package com.koreanlearning.roadmap.dto;

import com.koreanlearning.roadmap.RoadmapDayStatus;
import java.time.LocalDateTime;
import java.util.List;

public record RoadmapDayResponse(
        Long id, Integer dayNumber, String title, String description, String skill,
        Integer estimatedMinutes, RoadmapDayStatus status, Integer studiedMinutes,
        LocalDateTime startedAt, LocalDateTime completedAt, List<RoadmapTaskResponse> tasks
) {}
