package com.koreanlearning.goal.dto;

import com.koreanlearning.goal.FocusSkill;
import com.koreanlearning.goal.GoalType;
import com.koreanlearning.goal.KoreanLevel;
import com.koreanlearning.goal.TopikLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateLearningGoalRequest(
        @NotNull GoalType goalType,
        @NotNull KoreanLevel currentLevel,
        @NotNull KoreanLevel targetLevel,
        TopikLevel targetTopikLevel,
        @NotNull @Min(5) @Max(240) Integer dailyStudyMinutes,
        LocalDate targetDate,
        FocusSkill focusSkill
) {
}
