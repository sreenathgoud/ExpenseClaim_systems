package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserProfileUpdateRequestDto(
        @NotBlank @Size(max = 50) String username
) {
}
