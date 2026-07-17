package com.koreanlearning.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.koreanlearning.auth.dto.AuthResponse;
import com.koreanlearning.auth.dto.CurrentUserResponse;
import com.koreanlearning.auth.dto.LoginRequest;
import com.koreanlearning.auth.dto.RegisterRequest;
import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.security.CustomUserDetailsService;
import com.koreanlearning.security.JwtService;
import com.koreanlearning.user.Role;
import com.koreanlearning.user.RoleName;
import com.koreanlearning.user.RoleRepository;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserAccountRepository userAccountRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private CustomUserDetailsService userDetailsService;
    @Mock private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userAccountRepository,
                roleRepository,
                passwordEncoder,
                authenticationManager,
                userDetailsService,
                jwtService
        );
    }

    @Test
    void shouldRegisterNewUserWithStudentRoleAndHashedPassword() {
        Role studentRole = role(1L, RoleName.STUDENT);
        UserDetails userDetails = userDetails("student@example.com", "hashed-password");
        when(userAccountRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.STUDENT)).thenReturn(Optional.of(studentRole));
        when(passwordEncoder.encode("secret123")).thenReturn("hashed-password");
        when(userAccountRepository.save(any(UserAccount.class))).thenAnswer(invocation -> {
            UserAccount account = invocation.getArgument(0);
            account.setId(10L);
            return account;
        });
        when(userDetailsService.loadUserByUsername("student@example.com")).thenReturn(userDetails);
        when(jwtService.generateToken(userDetails)).thenReturn("jwt-token");
        ArgumentCaptor<UserAccount> accountCaptor = ArgumentCaptor.forClass(UserAccount.class);

        AuthResponse response = authService.register(
                new RegisterRequest(" Student@Example.com ", "secret123", " Nguyễn Minh ")
        );

        verify(userAccountRepository).save(accountCaptor.capture());
        assertThat(accountCaptor.getValue().getPasswordHash()).isEqualTo("hashed-password");
        assertThat(accountCaptor.getValue().getPasswordHash()).isNotEqualTo("secret123");
        assertThat(accountCaptor.getValue().getRoles()).extracting(Role::getName).containsExactly(RoleName.STUDENT);
        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.roles()).containsExactly("STUDENT");
        assertThat(response.fullName()).isEqualTo("Nguyễn Minh");
    }

    @Test
    void shouldRejectDuplicateEmailDuringRegistration() {
        when(userAccountRepository.existsByEmail("student@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("student@example.com", "secret123", "Nguyễn Minh")
        )).isInstanceOf(BadRequestException.class).hasMessageContaining("Email");

        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }

    @Test
    void shouldReturnTokenForCorrectLogin() {
        UserDetails principal = userDetails("student@example.com", "hashed-password");
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
        );
        UserAccount account = account(10L, "student@example.com", RoleName.STUDENT);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(userAccountRepository.findByEmail("student@example.com")).thenReturn(Optional.of(account));
        when(jwtService.generateToken(principal)).thenReturn("jwt-token");

        AuthResponse response = authService.login(new LoginRequest("student@example.com", "secret123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.userId()).isEqualTo(10L);
    }

    @Test
    void shouldRejectLoginWithWrongPassword() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("student@example.com", "wrong-password")
        )).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void shouldReturnCurrentUserInformation() {
        UserAccount account = account(10L, "student@example.com", RoleName.STUDENT);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "student@example.com",
                null
        );
        when(userAccountRepository.findByEmail("student@example.com")).thenReturn(Optional.of(account));

        CurrentUserResponse response = authService.getCurrentUser(authentication);

        assertThat(response.userId()).isEqualTo(10L);
        assertThat(response.email()).isEqualTo("student@example.com");
        assertThat(response.fullName()).isEqualTo("Nguyễn Minh");
        assertThat(response.roles()).containsExactly("STUDENT");
        assertThat(response.enabled()).isTrue();
    }

    private UserDetails userDetails(String email, String password) {
        return User.withUsername(email)
                .password(password)
                .authorities("ROLE_STUDENT")
                .build();
    }

    private UserAccount account(Long id, String email, RoleName roleName) {
        UserAccount account = new UserAccount(email, "hashed-password", "Nguyễn Minh");
        account.setId(id);
        account.getRoles().add(role(1L, roleName));
        return account;
    }

    private Role role(Long id, RoleName name) {
        Role role = new Role(name, name.name());
        role.setId(id);
        return role;
    }
}
