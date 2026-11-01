package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.PasswordChangeRequestDto;
import org.example.dto.UserAccessUpdateRequestDto;
import org.example.dto.UserProfileUpdateRequestDto;
import org.example.dto.UserResponseDto;
import org.example.mapper.UserMapper;
import org.example.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @GetMapping("/me")
    public UserResponseDto getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return userMapper.toResponse(userService.getUserById(currentUserId(jwt)));
    }

    @PutMapping("/me")
    public UserResponseDto updateCurrentUser(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UserProfileUpdateRequestDto request
    ) {
        return userMapper.toResponse(userService.updateUser(currentUserId(jwt), request));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changeCurrentPassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PasswordChangeRequestDto request
    ) {
        userService.changePassword(currentUserId(jwt), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public List<UserResponseDto> getAllUsers() {
        return userService.getAllUsers().stream().map(userMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public UserResponseDto getUserById(@PathVariable Long id) {
        return userMapper.toResponse(userService.getUserById(id));
    }

    @GetMapping("/username/{username}")
    public UserResponseDto getUserByUsername(@PathVariable String username) {
        return userMapper.toResponse(userService.getUserByUsername(username));
    }

    @PutMapping("/{id}")
    public UserResponseDto updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserProfileUpdateRequestDto request
    ) {
        return userMapper.toResponse(userService.updateUser(id, request));
    }

    @PatchMapping("/{id}/access")
    public UserResponseDto updateUserAccess(
            @PathVariable Long id,
            @Valid @RequestBody UserAccessUpdateRequestDto request
    ) {
        return userMapper.toResponse(userService.updateAccess(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    private Long currentUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
