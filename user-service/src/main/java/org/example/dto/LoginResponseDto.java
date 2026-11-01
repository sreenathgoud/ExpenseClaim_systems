package org.example.dto;

import org.example.entity.User;

public record LoginResponseDto(
        String accessToken,
        String tokenType,
        long expiresIn,
        Long userId,
        String username,
        User.Role role
) {
}
