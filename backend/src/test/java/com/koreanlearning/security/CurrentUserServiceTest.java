package com.koreanlearning.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock private UserAccountRepository userAccountRepository;

    private CurrentUserService currentUserService;

    @BeforeEach
    void setUp() {
        currentUserService = new CurrentUserService(userAccountRepository);
    }

    @Test
    void shouldReturnCurrentUserIdAndEmailForValidAuthentication() {
        UserAccount account = new UserAccount("student@example.com", "hash", "Nguyễn Minh");
        account.setId(10L);
        when(userAccountRepository.findByEmail("student@example.com")).thenReturn(Optional.of(account));

        assertThat(currentUserService.getCurrentUserId(authentication("student@example.com"))).isEqualTo(10L);
        assertThat(currentUserService.getCurrentUserEmail(authentication("student@example.com")))
                .isEqualTo("student@example.com");
    }

    @Test
    void shouldThrowWhenAuthenticatedEmailDoesNotExist() {
        when(userAccountRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> currentUserService.getCurrentUserId(authentication("missing@example.com")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("missing@example.com");
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(
                email,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );
    }
}
