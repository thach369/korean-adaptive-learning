package com.koreanlearning.learnerprofile;

import com.koreanlearning.learnerprofile.dto.LearnerSkillProfileResponse;
import com.koreanlearning.learnerprofile.dto.MasteryUpdateRequest;
import com.koreanlearning.learnerprofile.dto.SkillEvidenceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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

    public LearnerProfileController(LearnerProfileService learnerProfileService) {
        this.learnerProfileService = learnerProfileService;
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
