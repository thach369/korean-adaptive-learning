package com.koreanlearning.course.dto;

import com.koreanlearning.course.LessonKind;

public record LessonDetailResponse(
        Long id,
        String code,
        String title,
        String description,
        String content,
        Integer estimatedMinutes,
        LessonKind lessonKind,
        LessonProgressResponse progress
) {
}
