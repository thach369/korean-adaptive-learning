package com.koreanlearning.recommendation;

import com.koreanlearning.recommendation.dto.DailyPlanResponse;
import com.koreanlearning.recommendation.dto.GenerateRecommendationRequest;
import com.koreanlearning.recommendation.dto.GenerateMyRecommendationRequest;
import com.koreanlearning.recommendation.dto.RecommendationResponse;
import com.koreanlearning.recommendation.dto.UpdateRecommendationStatusRequest;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recommendations")
@Tag(name = "Recommendation Engine", description = "Generate personalized learning recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final CurrentUserService currentUserService;

    public RecommendationController(
            RecommendationService recommendationService,
            CurrentUserService currentUserService
    ) {
        this.recommendationService = recommendationService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/me/daily-plan")
    @Operation(summary = "Generate a daily plan for the current user")
    DailyPlanResponse generateMyDailyPlan(
            Authentication authentication,
            @Valid @RequestBody GenerateMyRecommendationRequest request
    ) {
        return recommendationService.generateDailyPlan(new GenerateRecommendationRequest(
                currentUserService.getCurrentUserId(authentication),
                request.availableMinutes(),
                request.limit()
        ));
    }

    @GetMapping("/me")
    @Operation(summary = "Get all recommendations of the current user")
    List<RecommendationResponse> getMyRecommendations(Authentication authentication) {
        return recommendationService.getRecommendationsByUser(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/pending")
    @Operation(summary = "Get pending recommendations of the current user")
    List<RecommendationResponse> getMyPendingRecommendations(Authentication authentication) {
        return recommendationService.getPendingRecommendationsByUser(currentUserService.getCurrentUserId(authentication));
    }

    @PostMapping("/daily-plan")
    @Operation(summary = "Generate a daily learning plan")
    DailyPlanResponse generateDailyPlan(@Valid @RequestBody GenerateRecommendationRequest request) {
        return recommendationService.generateDailyPlan(request);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get all recommendations of a user")
    List<RecommendationResponse> getRecommendationsByUser(@PathVariable Long userId) {
        return recommendationService.getRecommendationsByUser(userId);
    }

    @GetMapping("/users/{userId}/pending")
    @Operation(summary = "Get pending recommendations of a user")
    List<RecommendationResponse> getPendingRecommendationsByUser(@PathVariable Long userId) {
        return recommendationService.getPendingRecommendationsByUser(userId);
    }

    @PatchMapping("/{recommendationId}/status")
    @Operation(summary = "Update recommendation status")
    RecommendationResponse updateStatus(
            @PathVariable Long recommendationId,
            @Valid @RequestBody UpdateRecommendationStatusRequest request
    ) {
        return recommendationService.updateStatus(recommendationId, request);
    }

    @PatchMapping("/{recommendationId}/complete")
    @Operation(summary = "Mark recommendation as completed")
    RecommendationResponse completeRecommendation(@PathVariable Long recommendationId) {
        return recommendationService.completeRecommendation(recommendationId);
    }
}
