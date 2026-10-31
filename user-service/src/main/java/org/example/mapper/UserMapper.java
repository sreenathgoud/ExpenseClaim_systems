package org.example.mapper;

import org.example.dto.UserProfileUpdateRequestDto;
import org.example.dto.UserResponseDto;
import org.example.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public void updateEntity(UserProfileUpdateRequestDto request, User user) {
        user.setUsername(request.username());
    }

    public UserResponseDto toResponse(User user) {
        return new UserResponseDto(
                user.getUserId(),
                user.getUsername(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
