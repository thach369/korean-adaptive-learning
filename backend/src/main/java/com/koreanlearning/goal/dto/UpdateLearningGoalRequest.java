package com.koreanlearning.goal.dto;

import com.koreanlearning.goal.FocusSkill;
import com.koreanlearning.goal.GoalType;
import com.koreanlearning.goal.KoreanLevel;
import com.koreanlearning.goal.TopikLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;

public record UpdateLearningGoalRequest(
        GoalType goalType,
        KoreanLevel currentLevel,
        KoreanLevel targetLevel,
        TopikLevel targetTopikLevel,
        @Min(5) @Max(240) Integer dailyStudyMinutes,
        LocalDate targetDate,
        FocusSkill focusSkill,
        Boolean active
) {
}
