package org.example.service;

import org.example.dto.PasswordChangeRequestDto;
import org.example.dto.UserAccessUpdateRequestDto;
import org.example.dto.UserProfileUpdateRequestDto;
import org.example.entity.User;
import org.example.exception.DuplicateUsernameException;
import org.example.exception.UserNotFoundException;
import org.example.mapper.UserMapper;
import org.example.repository.DepartmentRepository;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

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
    private DepartmentRepository departmentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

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
    void updateUserUpdatesUsernameAndSaves() {
        User existingUser = new User();
        existingUser.setUserId(7L);
        existingUser.setUsername("alice");
        UserProfileUpdateRequestDto request = new UserProfileUpdateRequestDto("alice-new");
        when(userRepository.findById(7L)).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsername("alice-new")).thenReturn(false);
        when(userRepository.save(existingUser)).thenReturn(existingUser);

        User result = userService.updateUser(7L, request);

        assertSame(existingUser, result);
        verify(userMapper).updateEntity(request, existingUser);
        verify(userRepository).save(existingUser);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void updateUserRejectsUsernameOwnedByAnotherUser() {
        User existingUser = new User();
        existingUser.setUsername("old-name");
        UserProfileUpdateRequestDto request = new UserProfileUpdateRequestDto("alice");
        when(userRepository.findById(7L)).thenReturn(Optional.of(existingUser));
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThrows(DuplicateUsernameException.class, () -> userService.updateUser(7L, request));

        verify(userMapper, never()).updateEntity(any(), any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateAccessChangesRoleAndActiveState() {
        User user = new User();
        user.setRole(User.Role.EMPLOYEE);
        user.setActive(true);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        User result = userService.updateAccess(
                7L,
                new UserAccessUpdateRequestDto(User.Role.MANAGER, false));

        assertSame(user, result);
        assertEquals(User.Role.MANAGER, user.getRole());
        assertFalse(user.isActive());
    }

    @Test
    void updateAccessRejectsDeactivatingAnAssignedManager() {
        User user = new User();
        user.setRole(User.Role.MANAGER);
        user.setEmployee(new org.example.entity.Employee());
        user.getEmployee().setEmployeeId(12L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(departmentRepository.existsByManager_EmployeeId(12L)).thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> userService.updateAccess(
                7L,
                new UserAccessUpdateRequestDto(User.Role.MANAGER, false)));

        verify(userRepository, never()).save(any());
    }

    @Test
    void changePasswordRequiresCurrentPasswordAndSavesHash() {
        User user = new User();
        user.setPasswordHash("old-hash");
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old-password", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        userService.changePassword(7L, new PasswordChangeRequestDto("old-password", "new-password"));

        assertEquals("new-hash", user.getPasswordHash());
        verify(userRepository).save(user);
    }

    @Test
    void changePasswordRejectsIncorrectCurrentPassword() {
        User user = new User();
        user.setPasswordHash("old-hash");
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "old-hash")).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> userService.changePassword(
                7L,
                new PasswordChangeRequestDto("wrong-password", "new-password")));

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
