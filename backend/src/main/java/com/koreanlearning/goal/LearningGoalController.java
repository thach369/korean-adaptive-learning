package com.koreanlearning.goal;

import com.koreanlearning.auth.AuthService;
import com.koreanlearning.goal.dto.CreateLearningGoalRequest;
import com.koreanlearning.goal.dto.LearningGoalResponse;
import com.koreanlearning.goal.dto.UpdateLearningGoalRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/goals")
@Tag(name = "Learning Goal", description = "Manage the authenticated learner's Korean learning goals")
public class LearningGoalController {

    private final LearningGoalService learningGoalService;
    private final AuthService authService;

    public LearningGoalController(LearningGoalService learningGoalService, AuthService authService) {
        this.learningGoalService = learningGoalService;
        this.authService = authService;
    }

    @PostMapping("/me")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new active goal for the current user")
    public LearningGoalResponse createGoal(
            Authentication authentication,
            @Valid @RequestBody CreateLearningGoalRequest request
    ) {
        return learningGoalService.createGoal(currentUserId(authentication), request);
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current user's active goal")
    public LearningGoalResponse getActiveGoal(Authentication authentication) {
        return learningGoalService.getActiveGoal(currentUserId(authentication));
    }

    @GetMapping("/me/history")
    @Operation(summary = "Get the current user's goal history")
    public List<LearningGoalResponse> getGoalHistory(Authentication authentication) {
        return learningGoalService.getGoalsByUser(currentUserId(authentication));
    }

    @PutMapping("/me/{goalId}")
    @Operation(summary = "Update a goal owned by the current user")
    public LearningGoalResponse updateGoal(
            Authentication authentication,
            @PathVariable Long goalId,
            @Valid @RequestBody UpdateLearningGoalRequest request
    ) {
        return learningGoalService.updateGoal(currentUserId(authentication), goalId, request);
    }

    @PatchMapping("/me/{goalId}/deactivate")
    @Operation(summary = "Deactivate a goal owned by the current user")
    public LearningGoalResponse deactivateGoal(Authentication authentication, @PathVariable Long goalId) {
        return learningGoalService.deactivateGoal(currentUserId(authentication), goalId);
    }

    private Long currentUserId(Authentication authentication) {
        return authService.getCurrentUser(authentication).userId();
    }
}
