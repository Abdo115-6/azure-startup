package com.smarterp.auth.mapper;

import com.smarterp.auth.dto.AuthResponse;
import com.smarterp.auth.entity.UserAccount;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public AuthResponse toResponse(UserAccount user, String token, long expiresInSeconds) {
        return new AuthResponse(token, "Bearer", expiresInSeconds, user.getId(), user.getEmail(),
                user.getDisplayName(), user.getRole().name());
    }
}