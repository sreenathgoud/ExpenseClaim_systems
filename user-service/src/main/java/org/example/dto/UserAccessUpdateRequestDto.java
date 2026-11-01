package org.example.dto;

import jakarta.validation.constraints.NotNull;
import org.example.entity.User;

public record UserAccessUpdateRequestDto(
        @NotNull User.Role role,
        @NotNull Boolean active
) {
}
