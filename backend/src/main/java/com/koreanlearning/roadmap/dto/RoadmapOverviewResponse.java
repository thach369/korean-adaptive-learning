package com.koreanlearning.roadmap.dto;

import java.util.List;

public record RoadmapOverviewResponse(
        Long templateId, String code, String title, String description, String examType,
        Integer durationDays, Integer estimatedDailyMinutes, RoadmapPlanResponse plan,
        List<RoadmapDayResponse> days
) {}
