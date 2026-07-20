package com.koreanlearning.course.dto;

import com.koreanlearning.course.LessonAccessType;
import com.koreanlearning.course.LessonKind;
import com.koreanlearning.course.LessonRoadmapStatus;

public record LessonRoadmapItemResponse(
        Long id,
        String code,
        String title,
        String description,
        Integer orderIndex,
        Integer estimatedMinutes,
        LessonKind lessonKind,
        LessonAccessType accessType,
        LessonRoadmapStatus status,
        String statusLabel,
        String lockReason,
        Integer currentStep,
        Long stepCount
) {
}
