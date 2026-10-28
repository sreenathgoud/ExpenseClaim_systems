package org.example.dto;

import org.example.entity.User;

import java.time.LocalDateTime;

public record UserResponseDto(
        Long userId,
        String username,
        User.Role role,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
