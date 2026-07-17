package com.koreanlearning.dashboard;

import com.koreanlearning.dashboard.dto.DashboardSummaryResponse;
import com.koreanlearning.dashboard.dto.ErrorSummaryItem;
import com.koreanlearning.dashboard.dto.LearningStatsResponse;
import com.koreanlearning.dashboard.dto.SkillSummaryItem;
import com.koreanlearning.dashboard.dto.TodayPlanResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Aggregated learner dashboard read APIs")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/users/{userId}/summary")
    @Operation(summary = "Get learner dashboard summary")
    public DashboardSummaryResponse getSummary(@PathVariable @Positive Long userId) {
        return dashboardService.getDashboardSummary(userId);
    }

    @GetMapping("/users/{userId}/stats")
    @Operation(summary = "Get learner aggregate statistics")
    public LearningStatsResponse getStats(@PathVariable @Positive Long userId) {
        return dashboardService.getLearningStats(userId);
    }

    @GetMapping("/users/{userId}/weakest-skills")
    @Operation(summary = "Get weakest skills ordered by mastery ascending")
    public List<SkillSummaryItem> getWeakestSkills(
            @PathVariable @Positive Long userId,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ) {
        return dashboardService.getWeakestSkills(userId, limit);
    }

    @GetMapping("/users/{userId}/strongest-skills")
    @Operation(summary = "Get strongest skills ordered by mastery descending")
    public List<SkillSummaryItem> getStrongestSkills(
            @PathVariable @Positive Long userId,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ) {
        return dashboardService.getStrongestSkills(userId, limit);
    }

    @GetMapping("/users/{userId}/recent-errors")
    @Operation(summary = "Get most recent learner errors")
    public List<ErrorSummaryItem> getRecentErrors(
            @PathVariable @Positive Long userId,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ) {
        return dashboardService.getRecentErrors(userId, limit);
    }

    @GetMapping("/users/{userId}/today-plan")
    @Operation(summary = "Get up to five pending recommendations for today")
    public TodayPlanResponse getTodayPlan(@PathVariable @Positive Long userId) {
        return dashboardService.getTodayPlan(userId);
    }
}
