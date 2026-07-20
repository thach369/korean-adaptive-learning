package com.koreanlearning.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.koreanlearning.config.SecurityConfig;
import com.koreanlearning.dashboard.DashboardController;
import com.koreanlearning.dashboard.DashboardService;
import com.koreanlearning.errornotebook.ErrorNotebookController;
import com.koreanlearning.errornotebook.ErrorNotebookService;
import com.koreanlearning.learnerprofile.LearnerProfileController;
import com.koreanlearning.learnerprofile.LearnerProfileService;
import com.koreanlearning.learnerprofile.CompetencyAssessmentService;
import com.koreanlearning.quiz.QuizController;
import com.koreanlearning.quiz.QuizService;
import com.koreanlearning.quiz.dto.CreateQuizSessionRequest;
import com.koreanlearning.recommendation.RecommendationController;
import com.koreanlearning.recommendation.RecommendationService;
import com.koreanlearning.recommendation.dto.GenerateRecommendationRequest;
import com.koreanlearning.writing.WritingCorrectionController;
import com.koreanlearning.writing.WritingCorrectionService;
import com.koreanlearning.writing.WritingTopic;
import com.koreanlearning.writing.dto.WritingCorrectionRequest;
import java.util.List;
import com.koreanlearning.learnerprofile.dto.CompetencyProfileResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;

@WebMvcTest(controllers = {
        DashboardController.class,
        ErrorNotebookController.class,
        RecommendationController.class,
        LearnerProfileController.class,
        WritingCorrectionController.class,
        QuizController.class
})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class MeEndpointsControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private DashboardService dashboardService;
    @MockitoBean private ErrorNotebookService errorNotebookService;
    @MockitoBean private RecommendationService recommendationService;
    @MockitoBean private LearnerProfileService learnerProfileService;
    @MockitoBean private CompetencyAssessmentService competencyAssessmentService;
    @MockitoBean private WritingCorrectionService writingCorrectionService;
    @MockitoBean private QuizService quizService;
    @MockitoBean private CurrentUserService currentUserService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        when(currentUserService.getCurrentUserId(any())).thenReturn(10L);
    }

    @Test
    void shouldReturnUnauthorizedForDashboardMeWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/me/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldReturnCurrentUserCompetencies() throws Exception {
        when(competencyAssessmentService.getProfile(10L))
                .thenReturn(new CompetencyProfileResponse(List.of(), List.of(), false));

        mockMvc.perform(get("/api/v1/learner-profiles/me/competencies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.radarAvailable").value(false));

        verify(competencyAssessmentService).getProfile(10L);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldReturnWritingPromptBankForAuthenticatedUser() throws Exception {
        when(writingCorrectionService.getPrompts()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/writing/me/prompts"))
                .andExpect(status().isOk());

        verify(writingCorrectionService).getPrompts();
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldSuggestWritingPromptForSelectedTopic() throws Exception {
        mockMvc.perform(get("/api/v1/writing/me/prompts/suggested").param("topic", "SCHOOL"))
                .andExpect(status().isOk());

        verify(writingCorrectionService).getSuggestedPrompt(10L, WritingTopic.SCHOOL);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldCallDashboardServiceWithCurrentUserId() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/me/summary"))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboardSummary(10L);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldCreateWritingCorrectionWithoutClientUserId() throws Exception {
        mockMvc.perform(post("/api/v1/writing/me/corrections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"저는 학교에 공부해요\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<WritingCorrectionRequest> captor = ArgumentCaptor.forClass(WritingCorrectionRequest.class);
        verify(writingCorrectionService).correctWriting(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().userId()).isEqualTo(10L);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().text()).isEqualTo("저는 학교에 공부해요");
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldGenerateRecommendationPlanWithCurrentUserId() throws Exception {
        mockMvc.perform(post("/api/v1/recommendations/me/daily-plan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"availableMinutes\":30,\"limit\":5}"))
                .andExpect(status().isOk());

        ArgumentCaptor<GenerateRecommendationRequest> captor =
                ArgumentCaptor.forClass(GenerateRecommendationRequest.class);
        verify(recommendationService).generateDailyPlan(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().userId()).isEqualTo(10L);
        org.assertj.core.api.Assertions.assertThat(captor.getValue().availableMinutes()).isEqualTo(30);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldGetOnlyCurrentUserErrors() throws Exception {
        when(errorNotebookService.getErrorsByUser(10L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/errors/me"))
                .andExpect(status().isOk());

        verify(errorNotebookService).getErrorsByUser(10L);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldCreateQuizSessionWithCurrentUserId() throws Exception {
        mockMvc.perform(post("/api/v1/quiz-sessions/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purpose\":\"ADAPTIVE\"}"))
                .andExpect(status().isCreated());

        ArgumentCaptor<CreateQuizSessionRequest> captor = ArgumentCaptor.forClass(CreateQuizSessionRequest.class);
        verify(quizService).createSession(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().userId()).isEqualTo(10L);
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldKeepOldUserIdEndpointWorking() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/users/99/summary"))
                .andExpect(status().isOk());

        verify(dashboardService).getDashboardSummary(99L);
    }
}
