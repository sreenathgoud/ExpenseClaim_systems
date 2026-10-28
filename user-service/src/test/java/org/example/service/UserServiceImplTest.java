package org.example.service;

import org.example.dto.UserRequestDto;
import org.example.entity.User;
import org.example.exception.DuplicateUsernameException;
import org.example.exception.UserNotFoundException;
import org.example.mapper.UserMapper;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    private UserRequestDto request;

    @BeforeEach
    void setUp() {
        request = new UserRequestDto("alice", "plain-password", User.Role.EMPLOYEE, true);
    }

    @Test
    void createUserMapsRequestEncodesPasswordAndSaves() {
        User mappedUser = new User();
        User savedUser = new User();
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(mappedUser);
        when(passwordEncoder.encode("plain-password")).thenReturn("bcrypt-hash");
        when(userRepository.save(mappedUser)).thenReturn(savedUser);

        User result = userService.createUser(request);

        assertSame(savedUser, result);
        assertEquals("bcrypt-hash", mappedUser.getPasswordHash());
        verify(userRepository).existsByUsername("alice");
        verify(userMapper).toEntity(request);
        verify(userRepository).save(mappedUser);
    }

    @Test
    void createUserRejectsDuplicateUsername() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThrows(DuplicateUsernameException.class, () -> userService.createUser(request));

        verify(userMapper, never()).toEntity(any());
        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void getUserByIdReturnsUser() {
        User user = new User();
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        assertSame(user, userService.getUserById(7L));
    }

    @Test
    void getUserByIdThrowsWhenMissing() {
        when(userRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUserById(7L));
    }

    @Test
    void getUserByUsernameReturnsUser() {
        User user = new User();
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        assertSame(user, userService.getUserByUsername("alice"));
    }

    @Test
    void getUserByUsernameThrowsWhenMissing() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getUserByUsername("alice"));
    }

    @Test
    void getAllUsersReturnsRepositoryResults() {
        List<User> users = List.of(new User(), new User());
        when(userRepository.findAll()).thenReturn(users);

        assertSame(users, userService.getAllUsers());
    }

    @Test
    void updateUserUpdatesAndSavesExistingUser() {
        User existingUser = new User();
        existingUser.setUserId(7L);
        existingUser.setUsername("alice");
        when(userRepository.findById(7L)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(existingUser)).thenReturn(existingUser);

        User result = userService.updateUser(7L, request);

        assertSame(existingUser, result);
        verify(userMapper).updateEntity(request, existingUser);
        verify(userRepository).save(existingUser);
        verify(passwordEncoder).encode("plain-password");
    }

    @Test
    void updateUserRejectsUsernameOwnedByAnotherUser() {
        User existingUser = new User();
        existingUser.setUsername("old-name");
        when(userRepository.findById(7L)).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThrows(DuplicateUsernameException.class, () -> userService.updateUser(7L, request));

        verify(userMapper, never()).updateEntity(any(), any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteUserLoadsAndDeletesExistingUser() {
        User existingUser = new User();
        when(userRepository.findById(7L)).thenReturn(Optional.of(existingUser));

        userService.deleteUser(7L);

        verify(userRepository).delete(existingUser);
    }
}
