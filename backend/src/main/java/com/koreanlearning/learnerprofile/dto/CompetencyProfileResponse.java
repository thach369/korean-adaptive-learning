package com.koreanlearning.learnerprofile.dto;

import java.util.List;

public record CompetencyProfileResponse(
        List<CompetencySkillResponse> primarySkills,
        List<CompetencySkillResponse> foundationSkills,
        boolean radarAvailable
) {
}
