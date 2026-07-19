package com.koreanlearning.roadmap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.roadmap.dto.MiniTestResultResponse;
import com.koreanlearning.roadmap.dto.RoadmapDayResponse;
import com.koreanlearning.roadmap.dto.SubmitMiniTestRequest;
import com.koreanlearning.roadmap.dto.SubmitRoadmapAnswerRequest;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RoadmapQuestionServiceTest {
    @Mock RoadmapService roadmapService;
    @Mock RoadmapQuestionRepository questionRepository;
    @Mock RoadmapQuestionAttemptRepository attemptRepository;
    @Mock MiniTestResultRepository resultRepository;
    @Mock UserAccountRepository userRepository;
    @Mock RoadmapAdaptiveIntegrationService adaptiveIntegrationService;
    @Mock CompetencyAssessmentService competencyAssessmentService;
    RoadmapQuestionService service;
    RoadmapPlan plan;
    UserAccount user;
    List<RoadmapQuestion> questions;

    @BeforeEach
    void setUp() {
        service = new RoadmapQuestionService(roadmapService, questionRepository, attemptRepository,
                resultRepository, userRepository, new ObjectMapper(), adaptiveIntegrationService,
                competencyAssessmentService);
        user = new UserAccount("mini@example.com", "hash", "Mini Learner"); user.setId(10L);
        RoadmapTemplate template = new RoadmapTemplate("topik_i_7_day", "7 ngày", "Demo", "TOPIK_I", 7, 20); template.setId(1L);
        plan = new RoadmapPlan(user, template); plan.setId(20L);
        questions = new ArrayList<>();
        for (int index = 1; index <= 10; index++) {
            RoadmapQuestion question = org.mockito.Mockito.mock(RoadmapQuestion.class);
            org.mockito.Mockito.lenient().when(question.getId()).thenReturn((long) index);
            org.mockito.Mockito.lenient().when(question.getCorrectAnswer()).thenReturn("Đúng");
            org.mockito.Mockito.lenient().when(question.getSection()).thenReturn(index <= 5 ? RoadmapQuestionSection.LISTENING : RoadmapQuestionSection.READING);
            org.mockito.Mockito.lenient().when(question.getSkill()).thenReturn(index <= 5 ? "Nghe hiểu" : "Đọc hiểu");
            org.mockito.Mockito.lenient().when(question.getType()).thenReturn(index <= 5 ? RoadmapQuestionType.AUDIO_MULTIPLE_CHOICE : RoadmapQuestionType.MULTIPLE_CHOICE);
            org.mockito.Mockito.lenient().when(question.getExplanation()).thenReturn("Giải thích");
            questions.add(question);
        }
    }

    @Test
    void miniTestCalculatesListeningAndReadingScoresCorrectly() {
        mockMiniTestContext();
        List<SubmitRoadmapAnswerRequest> answers = new ArrayList<>();
        for (int index = 1; index <= 10; index++) {
            boolean wrong = index == 1 || index == 6 || index == 7;
            answers.add(new SubmitRoadmapAnswerRequest((long) index, wrong ? "Sai" : "Đúng"));
        }

        MiniTestResultResponse result = service.submitMiniTest(10L, new SubmitMiniTestRequest(answers, 17));

        assertThat(result.listeningCorrect()).isEqualTo(4);
        assertThat(result.readingCorrect()).isEqualTo(3);
        assertThat(result.totalCorrect()).isEqualTo(7);
        assertThat(result.accuracy()).isEqualTo(70.0);
        assertThat(result.answers()).hasSize(10);
        verify(roadmapService).completeDay(10L, 7, new com.koreanlearning.roadmap.dto.CompleteRoadmapDayRequest(17));
        verify(adaptiveIntegrationService).refreshRecommendations(10L);
        verify(adaptiveIntegrationService, org.mockito.Mockito.times(3)).recordWrongAnswer(any(), any(), any());
    }

    @Test
    void correctPracticeAnswerDoesNotCreateErrorNotebookEntry() {
        RoadmapQuestion question = org.mockito.Mockito.mock(RoadmapQuestion.class);
        RoadmapDayTemplate dayTemplate = org.mockito.Mockito.mock(RoadmapDayTemplate.class);
        when(roadmapService.getDay(10L, 1)).thenReturn(new RoadmapDayResponse(
                1L, 1, "Ngày 1", "Demo", "Từ vựng", 20,
                RoadmapDayStatus.AVAILABLE, 0, null, null, List.of()));
        when(roadmapService.requirePlan(10L)).thenReturn(plan);
        when(questionRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(question));
        when(question.getRoadmapDayTemplate()).thenReturn(dayTemplate);
        when(dayTemplate.getDayNumber()).thenReturn(1);
        when(question.getCorrectAnswer()).thenReturn("학교");
        when(question.getId()).thenReturn(1L);
        when(question.getSkill()).thenReturn("Từ vựng");
        when(question.getType()).thenReturn(RoadmapQuestionType.MULTIPLE_CHOICE);
        when(question.getExplanation()).thenReturn("Giải thích");
        when(userRepository.findById(10L)).thenReturn(Optional.of(user));

        service.answer(10L, 1, new SubmitRoadmapAnswerRequest(1L, "학교"));

        verify(adaptiveIntegrationService, never()).recordWrongAnswer(any(), any(), any());
    }

    @Test
    void miniTestRejectsMissingAnswers() {
        mockMiniTestContext();

        assertThatThrownBy(() -> service.submitMiniTest(10L,
                new SubmitMiniTestRequest(List.of(new SubmitRoadmapAnswerRequest(1L, "Đúng")), 5)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("đầy đủ 10 câu");
    }

    private void mockMiniTestContext() {
        when(roadmapService.getDay(10L, 7)).thenReturn(new RoadmapDayResponse(
                70L, 7, "Mini Test", "Demo", "Nghe · Đọc", 20,
                RoadmapDayStatus.AVAILABLE, 0, null, null, List.of()));
        when(roadmapService.requirePlan(10L)).thenReturn(plan);
        when(resultRepository.findByRoadmapPlanId(20L)).thenReturn(Optional.empty());
        when(questionRepository.findByRoadmapDayTemplateIdAndActiveTrueOrderByOrderIndexAsc(70L)).thenReturn(questions);
        org.mockito.Mockito.lenient().when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        org.mockito.Mockito.lenient().when(attemptRepository.save(any(RoadmapQuestionAttempt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        org.mockito.Mockito.lenient().when(resultRepository.save(any(MiniTestResult.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }
}
