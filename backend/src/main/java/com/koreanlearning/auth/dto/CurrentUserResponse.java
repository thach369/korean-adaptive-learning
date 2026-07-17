package com.koreanlearning.auth.dto;

import com.koreanlearning.user.UserStatus;
import java.util.List;

public record CurrentUserResponse(
        Long userId,
        String email,
        String fullName,
        List<String> roles,
        UserStatus status,
        Boolean enabled
) {
}
