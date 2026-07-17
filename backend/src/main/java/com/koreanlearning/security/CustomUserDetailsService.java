package com.koreanlearning.security;

import com.koreanlearning.user.Role;
import com.koreanlearning.user.UserAccount;
import com.koreanlearning.user.UserAccountRepository;
import com.koreanlearning.user.UserStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserAccountRepository userAccountRepository;

    public CustomUserDetailsService(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserAccount account = userAccountRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản với email: " + email));
        String[] authorities = account.getRoles().stream()
                .map(Role::getName)
                .map(roleName -> "ROLE_" + roleName.name())
                .toArray(String[]::new);

        return User.builder()
                .username(account.getEmail())
                .password(account.getPasswordHash())
                .authorities(authorities)
                .disabled(!Boolean.TRUE.equals(account.getEnabled()) || account.getStatus() == UserStatus.DISABLED)
                .accountLocked(account.getStatus() == UserStatus.LOCKED)
                .build();
    }
}
