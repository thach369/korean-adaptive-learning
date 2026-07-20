package com.koreanlearning.roadmap;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.errornotebook.ErrorSourceType;
import com.koreanlearning.errornotebook.ErrorType;
import com.koreanlearning.recommendation.RecommendationService;
import com.koreanlearning.skill.Skill;
import com.koreanlearning.skill.SkillRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoadmapAdaptiveIntegrationServiceTest {

    @Mock ErrorNotebookService errorNotebookService;
    @Mock RecommendationService recommendationService;
    @Mock SkillRepository skillRepository;
    RoadmapAdaptiveIntegrationService service;

    @BeforeEach
    void setUp() {
        service = new RoadmapAdaptiveIntegrationService(errorNotebookService, recommendationService, skillRepository);
    }

    @Test
    void wrongParticleAnswerIsRecordedWithRoadmapSourceAndMappedSkill() {
        RoadmapQuestion question = mock(RoadmapQuestion.class);
        Skill skill = mock(Skill.class);
        when(question.getId()).thenReturn(12L);
        when(question.getQuestionText()).thenReturn("Chọn trợ từ đúng");
        when(question.getCorrectAnswer()).thenReturn("에");
        when(question.getExplanation()).thenReturn("Đích đến dùng 에.");
        when(question.getTags()).thenReturn("particle,e");
        when(question.getSkillTags()).thenReturn("[{\"skill\":\"vocabulary\"}]");
        when(question.getSkill()).thenReturn("Ngữ pháp");
        when(question.getDifficulty()).thenReturn(2);
        when(skill.getId()).thenReturn(4L);
        when(skillRepository.findByCode("particle_e_eseo")).thenReturn(Optional.of(skill));

        service.recordWrongAnswer(7L, question, "에서");

        verify(errorNotebookService).recordError(argThat(request ->
                request.userId().equals(7L)
                        && request.skillId().equals(4L)
                        && request.sourceType() == ErrorSourceType.ROADMAP
                        && request.sourceId().equals(12L)
                        && request.errorType() == ErrorType.PARTICLE_ERROR
                        && request.skillTags().contains("GRAMMAR")
                        && request.correctedText().equals("에")
        ));
    }

    @Test
    void miniTestCompletionRefreshesAdaptiveRecommendations() {
        service.refreshRecommendations(7L);

        verify(recommendationService).generateDailyPlan(argThat(request ->
                request.userId().equals(7L)
                        && request.availableMinutes().equals(20)
                        && request.limit().equals(5)
        ));
    }
}
