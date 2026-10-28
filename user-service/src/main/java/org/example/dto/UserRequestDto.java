package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.entity.User;

public record UserRequestDto(
        @NotBlank @Size(max = 50) String username,
        @NotBlank String password,
        @NotNull User.Role role,
        Boolean active
) {
}
