package com.koreanlearning.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.koreanlearning.auth.dto.AuthResponse;
import com.koreanlearning.auth.dto.CurrentUserResponse;
import com.koreanlearning.auth.dto.LoginRequest;
import com.koreanlearning.auth.dto.RegisterRequest;
import com.koreanlearning.config.SecurityConfig;
import com.koreanlearning.security.CustomUserDetailsService;
import com.koreanlearning.security.JwtAuthenticationFilter;
import com.koreanlearning.security.JwtService;
import com.koreanlearning.user.UserStatus;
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

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class AuthControllerTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private AuthService authService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    @Test
    void shouldRegisterAndReturnAccessToken() throws Exception {
        when(authService.register(any(RegisterRequest.class))).thenReturn(authResponse());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@example.com",
                                  "password": "secret123",
                                  "fullName": "Nguyễn Minh"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void shouldLoginAndReturnAccessToken() throws Exception {
        when(authService.login(any(LoginRequest.class))).thenReturn(authResponse());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@example.com",
                                  "password": "secret123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"));
    }

    @Test
    void shouldReturnUnauthorizedForMeWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldReturnCurrentUserForValidToken() throws Exception {
        prepareValidStudentToken();
        when(authService.getCurrentUser(any(Authentication.class))).thenReturn(currentUserResponse());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(10L))
                .andExpect(jsonPath("$.email").value("student@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"));
    }

    @Test
    void shouldReturnForbiddenWhenStudentAccessesAdminContent() throws Exception {
        prepareValidStudentToken();

        mockMvc.perform(get("/api/v1/skills")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isForbidden());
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

    private AuthResponse authResponse() {
        return new AuthResponse(
                "jwt-token",
                "Bearer",
                10L,
                "student@example.com",
                "Nguyễn Minh",
                List.of("STUDENT")
        );
    }

    private CurrentUserResponse currentUserResponse() {
        return new CurrentUserResponse(
                10L,
                "student@example.com",
                "Nguyễn Minh",
                List.of("STUDENT"),
                UserStatus.ACTIVE,
                true
        );
    }
}
