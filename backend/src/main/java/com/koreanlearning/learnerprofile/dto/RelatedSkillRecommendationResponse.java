package com.koreanlearning.learnerprofile.dto;

public record RelatedSkillRecommendationResponse(
        Long id,
        String title,
        String reason,
        String actionPath
) {
}
