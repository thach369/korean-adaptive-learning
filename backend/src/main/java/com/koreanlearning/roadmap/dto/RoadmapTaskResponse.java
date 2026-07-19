package com.koreanlearning.roadmap.dto;

import com.koreanlearning.roadmap.RoadmapTaskType;

public record RoadmapTaskResponse(Long id, RoadmapTaskType type, String title, Integer orderIndex) {}
