package com.koreanlearning.goal.dto;

import com.koreanlearning.goal.FocusSkill;
import com.koreanlearning.goal.GoalType;
import com.koreanlearning.goal.KoreanLevel;
import com.koreanlearning.goal.TopikLevel;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LearningGoalResponse(
        Long id,
        Long userId,
        GoalType goalType,
        KoreanLevel currentLevel,
        KoreanLevel targetLevel,
        TopikLevel targetTopikLevel,
        Integer dailyStudyMinutes,
        LocalDate targetDate,
        FocusSkill focusSkill,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
