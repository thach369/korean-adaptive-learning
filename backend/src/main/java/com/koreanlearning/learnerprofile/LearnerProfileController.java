package com.koreanlearning.learnerprofile;

import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.learnerprofile.dto.SkillEvidenceResponse;
import com.koreanlearning.learnerprofile.dto.CompetencyProfileResponse;
import com.koreanlearning.security.CurrentUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/learner-profiles")
@Tag(name = "Learner Profile", description = "Track learner mastery and skill evidence")
public class LearnerProfileController {

    private final LearnerProfileService learnerProfileService;
    private final CurrentUserService currentUserService;
    private final CompetencyAssessmentService competencyAssessmentService;

    public LearnerProfileController(
            LearnerProfileService learnerProfileService,
            CurrentUserService currentUserService,
            CompetencyAssessmentService competencyAssessmentService
    ) {
        this.learnerProfileService = learnerProfileService;
        this.currentUserService = currentUserService;
        this.competencyAssessmentService = competencyAssessmentService;
    }

    @GetMapping("/me/competencies")
    @Operation(summary = "Get the current user's aggregated competency profile")
    CompetencyProfileResponse getMyCompetencies(Authentication authentication) {
        return competencyAssessmentService.getProfile(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me")
    @Operation(summary = "Get all skill profiles of the current user")
    List<LearnerSkillProfileResponse> getMyProfiles(Authentication authentication) {
        return learnerProfileService.getProfilesByUser(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/me/skills/{skillId}")
    @Operation(summary = "Get the current user's profile for one skill")
    LearnerSkillProfileResponse getMyProfileBySkill(
            Authentication authentication,
            @PathVariable Long skillId
    ) {
        return learnerProfileService.getProfileByUserAndSkill(
                currentUserService.getCurrentUserId(authentication),
                skillId
        );
    }

    @GetMapping("/me/evidence")
    @Operation(summary = "Get all skill evidence of the current user")
    List<SkillEvidenceResponse> getMyEvidence(Authentication authentication) {
        return learnerProfileService.getEvidenceByUser(currentUserService.getCurrentUserId(authentication));
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "Get all skill profiles of a user")
    List<LearnerSkillProfileResponse> getProfilesByUser(@PathVariable Long userId) {
        return learnerProfileService.getProfilesByUser(userId);
    }

    @GetMapping("/users/{userId}/skills/{skillId}")
    @Operation(summary = "Get a user's profile for one skill")
    LearnerSkillProfileResponse getProfileByUserAndSkill(
            @PathVariable Long userId,
            @PathVariable Long skillId
    ) {
        return learnerProfileService.getProfileByUserAndSkill(userId, skillId);
    }

    @PostMapping("/mastery-events")
    @Operation(summary = "Record a mastery event and update learner profile")
    LearnerSkillProfileResponse updateMastery(@Valid @RequestBody MasteryUpdateRequest request) {
        return learnerProfileService.updateMastery(request);
    }

    @GetMapping("/users/{userId}/evidence")
    @Operation(summary = "Get all skill evidence of a user")
    List<SkillEvidenceResponse> getEvidenceByUser(@PathVariable Long userId) {
        return learnerProfileService.getEvidenceByUser(userId);
    }
}
