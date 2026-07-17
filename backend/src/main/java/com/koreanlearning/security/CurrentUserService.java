package com.koreanlearning.security;

import com.koreanlearning.common.exception.ResourceNotFoundException;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CurrentUserService {

    private final UserAccountRepository userAccountRepository;

    public CurrentUserService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    public Long getCurrentUserId(Authentication authentication) {
        return findCurrentUser(authentication).getId();
    }

    public String getCurrentUserEmail(Authentication authentication) {
        return findCurrentUser(authentication).getEmail();
    }

    private UserAccount findCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AuthenticationCredentialsNotFoundException("Chưa xác thực người dùng.");
        }
        String email = authentication.getName().trim().toLowerCase();
        return userAccountRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Không tìm thấy tài khoản hiện tại với email: " + email
                ));
    }
}
