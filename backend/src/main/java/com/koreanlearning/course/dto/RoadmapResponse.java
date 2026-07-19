package com.koreanlearning.course.dto;

import com.koreanlearning.goal.GoalType;
import com.koreanlearning.goal.TopikLevel;
import java.util.List;

public record RoadmapResponse(
        Long courseId,
        String courseCode,
        String courseTitle,
        String courseDescription,
        TopikLevel selectedTopikLevel,
        GoalType goalType,
        Integer dailyStudyMinutes,
        int completedLessons,
        int totalLessons,
        double progressPercent,
        Long continueLessonId,
        List<ChapterRoadmapResponse> chapters
) {
}
