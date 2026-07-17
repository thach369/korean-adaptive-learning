package com.koreanlearning.goal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.koreanlearning.auth.AuthService;
import com.koreanlearning.auth.dto.CurrentUserResponse;
import com.koreanlearning.config.SecurityConfig;
import com.koreanlearning.goal.dto.CreateLearningGoalRequest;
import com.koreanlearning.goal.dto.LearningGoalResponse;
import com.koreanlearning.security.CustomUserDetailsService;
import com.koreanlearning.security.JwtAuthenticationFilter;
import com.koreanlearning.security.JwtService;
import com.koreanlearning.user.UserStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LearningGoalController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class LearningGoalControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private LearningGoalService learningGoalService;
    @MockitoBean private AuthService authService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    @Test
    void shouldReturnUnauthorizedWhenCreatingGoalWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/goals/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldCreateGoalForAuthenticatedUser() throws Exception {
        prepareValidStudentToken();
        when(authService.getCurrentUser(any(Authentication.class))).thenReturn(currentUser());
        when(learningGoalService.createGoal(eq(10L), any(CreateLearningGoalRequest.class)))
                .thenReturn(goalResponse());

        mockMvc.perform(post("/api/v1/goals/me")
                        .header("Authorization", "Bearer valid-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(10L))
                .andExpect(jsonPath("$.goalType").value("TOPIK"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldGetActiveGoalForAuthenticatedUser() throws Exception {
        prepareValidStudentToken();
        when(authService.getCurrentUser(any(Authentication.class))).thenReturn(currentUser());
        when(learningGoalService.getActiveGoal(10L)).thenReturn(goalResponse());

        mockMvc.perform(get("/api/v1/goals/me")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.focusSkill").value("GRAMMAR"));
    }

    private void prepareValidStudentToken() {
        UserDetails userDetails = User.withUsername("student@example.com")
                .password("hashed-password")
                .authorities("ROLE_STUDENT")
                .build();
        when(jwtService.extractUsername("valid-token")).thenReturn("student@example.com");
        when(userDetailsService.loadUserByUsername("student@example.com")).thenReturn(userDetails);
        when(jwtService.isTokenValid("valid-token", userDetails)).thenReturn(true);
    }

    private CurrentUserResponse currentUser() {
        return new CurrentUserResponse(
                10L,
                "student@example.com",
                "Nguyễn Minh",
                List.of("STUDENT"),
                UserStatus.ACTIVE,
                true
        );
    }

    private LearningGoalResponse goalResponse() {
        return new LearningGoalResponse(
                1L,
                10L,
                GoalType.TOPIK,
                KoreanLevel.BEGINNER,
                KoreanLevel.ELEMENTARY,
                TopikLevel.TOPIK_2,
                30,
                LocalDate.now().plusMonths(3),
                FocusSkill.GRAMMAR,
                true,
                LocalDateTime.parse("2026-07-17T00:00:00"),
                LocalDateTime.parse("2026-07-17T00:00:00")
        );
    }

    private String validRequestJson() {
        return """
                {
                  "goalType": "TOPIK",
                  "currentLevel": "BEGINNER",
                  "targetLevel": "ELEMENTARY",
                  "targetTopikLevel": "TOPIK_2",
                  "dailyStudyMinutes": 30,
                  "targetDate": "2030-12-31",
                  "focusSkill": "GRAMMAR"
                }
                """;
    }
}
