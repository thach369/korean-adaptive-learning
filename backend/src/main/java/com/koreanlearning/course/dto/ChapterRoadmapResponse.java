package com.koreanlearning.course.dto;

import java.util.List;

public record ChapterRoadmapResponse(
        Long id,
        String code,
        String title,
        String description,
        Integer orderIndex,
        List<LessonRoadmapItemResponse> lessons
) {
}
