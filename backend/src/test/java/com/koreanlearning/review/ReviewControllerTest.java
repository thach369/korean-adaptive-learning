package com.koreanlearning.review;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.koreanlearning.config.SecurityConfig;
import com.koreanlearning.review.dto.StartReviewRequest;
import com.koreanlearning.review.dto.SubmitReviewAnswerRequest;
import com.koreanlearning.security.CurrentUserService;
import com.koreanlearning.security.CustomUserDetailsService;
import com.koreanlearning.security.JwtAuthenticationFilter;
import com.koreanlearning.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReviewController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class ReviewControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private ReviewService reviewService;
    @MockitoBean private CurrentUserService currentUserService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        when(currentUserService.getCurrentUserId(any())).thenReturn(10L);
    }

    @Test
    void shouldReturnUnauthorizedWhenStartingReviewWithoutToken() throws Exception {
        mockMvc.perform(post("/api/v1/reviews/me/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewType\":\"MIXED\",\"limit\":5}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldStartReviewForCurrentUser() throws Exception {
        mockMvc.perform(post("/api/v1/reviews/me/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewType\":\"MIXED\",\"limit\":5}"))
                .andExpect(status().isCreated());

        verify(reviewService).startReview(eq(10L), any(StartReviewRequest.class));
    }

    @Test
    @WithMockUser(username = "student@example.com", roles = "STUDENT")
    void shouldSubmitAnswerForCurrentUser() throws Exception {
        mockMvc.perform(post("/api/v1/reviews/me/sessions/100/items/200/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"answer\":\"학교에서 공부해요\",\"responseTimeSeconds\":12}"))
                .andExpect(status().isOk());

        verify(reviewService).submitAnswer(
                eq(10L), eq(100L), eq(200L), any(SubmitReviewAnswerRequest.class)
        );
    }
}
