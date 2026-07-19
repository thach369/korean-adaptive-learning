package com.koreanlearning.roadmap.dto;

import com.koreanlearning.roadmap.RoadmapQuestionSection;
import com.koreanlearning.roadmap.RoadmapQuestionType;
import java.util.List;

public record RoadmapQuestionResponse(
        Long id, RoadmapQuestionType type, RoadmapQuestionSection section, String skill,
        String question, String context, String audioText, List<String> options,
        List<String> tags, List<SkillTagResponse> skillTags, Integer difficulty
) {}
