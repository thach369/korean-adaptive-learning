package com.koreanlearning.dashboard;

import com.koreanlearning.dashboard.dto.DashboardSummaryResponse;
import com.koreanlearning.dashboard.dto.ErrorSummaryItem;
import com.koreanlearning.dashboard.dto.LearningStatsResponse;
import com.koreanlearning.dashboard.dto.SkillSummaryItem;
import com.koreanlearning.dashboard.dto.TodayPlanResponse;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.core.Authentication;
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
    private final CurrentUserService currentUserService;

    public DashboardController(DashboardService dashboardService, CurrentUserService currentUserService) {
        this.dashboardService = dashboardService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/me/summary")
    @Operation(summary = "Get the current learner's dashboard summary")
    public DashboardSummaryResponse getMySummary(Authentication authentication) {
        return dashboardService.getDashboardSummary(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/stats")
    @Operation(summary = "Get the current learner's aggregate statistics")
    public LearningStatsResponse getMyStats(Authentication authentication) {
        return dashboardService.getLearningStats(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/weakest-skills")
    @Operation(summary = "Get the current learner's weakest skills")
    public List<SkillSummaryItem> getMyWeakestSkills(
            Authentication authentication,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ) {
        return dashboardService.getWeakestSkills(currentUserService.getCurrentUserId(authentication), limit);
    }

    @GetMapping("/me/strongest-skills")
    @Operation(summary = "Get the current learner's strongest skills")
    public List<SkillSummaryItem> getMyStrongestSkills(
            Authentication authentication,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ) {
        return dashboardService.getStrongestSkills(currentUserService.getCurrentUserId(authentication), limit);
    }

    @GetMapping("/me/recent-errors")
    @Operation(summary = "Get the current learner's recent errors")
    public List<ErrorSummaryItem> getMyRecentErrors(
            Authentication authentication,
            @RequestParam(defaultValue = "5") @Min(1) @Max(50) int limit
    ) {
        return dashboardService.getRecentErrors(currentUserService.getCurrentUserId(authentication), limit);
    }

    @GetMapping("/me/today-plan")
    @Operation(summary = "Get the current learner's plan for today")
    public TodayPlanResponse getMyTodayPlan(Authentication authentication) {
        return dashboardService.getTodayPlan(currentUserService.getCurrentUserId(authentication));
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
