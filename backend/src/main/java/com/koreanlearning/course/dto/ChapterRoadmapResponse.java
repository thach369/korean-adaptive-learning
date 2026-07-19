package com.koreanlearning.course.dto;

import com.koreanlearning.course.LessonAccessType;
import java.util.List;

public record ChapterRoadmapResponse(
        Long id,
        String code,
        String title,
        String description,
        Integer orderIndex,
        LessonAccessType accessType,
        List<LessonRoadmapItemResponse> lessons
) {
}
