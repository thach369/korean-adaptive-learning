package com.koreanlearning.auth;

import com.koreanlearning.auth.dto.AuthResponse;
import com.koreanlearning.auth.dto.CurrentUserResponse;
import com.koreanlearning.auth.dto.LoginRequest;
import com.koreanlearning.auth.dto.RegisterRequest;
import com.koreanlearning.common.exception.BadRequestException;
import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.security.CustomUserDetailsService;
import com.koreanlearning.security.JwtService;
import com.koreanlearning.user.Role;
import com.koreanlearning.user.RoleName;
import com.koreanlearning.user.RoleRepository;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public AuthService(
            UserAccountRepository userAccountRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService,
            JwtService jwtService
    ) {
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userAccountRepository.existsByEmail(email)) {
            throw new BadRequestException("Email đã được sử dụng: " + email);
        }

        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy role STUDENT"));
        UserAccount account = new UserAccount(
                email,
                passwordEncoder.encode(request.password()),
                request.fullName().trim()
        );
        account.getRoles().add(studentRole);
        UserAccount savedAccount = userAccountRepository.save(account);

        UserDetails userDetails = userDetailsService.loadUserByUsername(savedAccount.getEmail());
        return toAuthResponse(savedAccount, jwtService.generateToken(userDetails));
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.password())
        );
        UserAccount account = findAccount(authentication.getName());
        return toAuthResponse(account, jwtService.generateToken((UserDetails) authentication.getPrincipal()));
    }

    public CurrentUserResponse getCurrentUser(Authentication authentication) {
        UserAccount account = findAccount(authentication.getName());
        return new CurrentUserResponse(
                account.getId(),
                account.getEmail(),
                account.getFullName(),
                roleNames(account),
                account.getStatus(),
                account.getEnabled()
        );
    }

    private UserAccount findAccount(String email) {
        return userAccountRepository.findByEmail(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản với email: " + email));
    }

    private AuthResponse toAuthResponse(UserAccount account, String token) {
        return new AuthResponse(
                token,
                "Bearer",
                account.getId(),
                account.getEmail(),
                account.getFullName(),
                roleNames(account)
        );
    }

    private List<String> roleNames(UserAccount account) {
        return account.getRoles().stream()
                .map(Role::getName)
                .map(Enum::name)
                .sorted()
                .toList();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
