package org.example.mapper;

import org.example.dto.UserRequestDto;
import org.example.dto.UserResponseDto;
import org.example.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toEntity(UserRequestDto request) {
        User user = new User();
        user.setUsername(request.username());
        user.setRole(request.role());
        if (request.active() != null) {
            user.setActive(request.active());
        }
        return user;
    }

    public void updateEntity(UserRequestDto request, User user) {
        user.setUsername(request.username());
        user.setRole(request.role());
        if (request.active() != null) {
            user.setActive(request.active());
        }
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
