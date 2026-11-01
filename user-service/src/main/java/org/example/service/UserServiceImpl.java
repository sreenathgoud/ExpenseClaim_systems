package org.example.service;

import org.example.entity.User;
import org.example.dto.PasswordChangeRequestDto;
import org.example.dto.UserAccessUpdateRequestDto;
import org.example.dto.UserProfileUpdateRequestDto;
import org.example.exception.DuplicateUsernameException;
import org.example.exception.UserNotFoundException;
import org.example.mapper.UserMapper;
import org.example.repository.DepartmentRepository;
import org.example.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(
            UserRepository userRepository,
            UserMapper userMapper,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public User updateUser(Long id, UserProfileUpdateRequestDto updatedUser) {
        User existingUser = getUserById(id);
        if (!existingUser.getUsername().equals(updatedUser.username())
                && userRepository.existsByUsername(updatedUser.username())) {
            throw new DuplicateUsernameException(updatedUser.username());
        }
        userMapper.updateEntity(updatedUser, existingUser);
        return userRepository.save(existingUser);
    }

    @Override
    public User updateAccess(Long id, UserAccessUpdateRequestDto access) {
        User user = getUserById(id);
        if (user.getRole() == User.Role.MANAGER
                && user.getEmployee() != null
                && departmentRepository.existsByManager_EmployeeId(user.getEmployee().getEmployeeId())
                && (access.role() != User.Role.MANAGER || !access.active())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unassign this manager from the department before changing their role or deactivating the account");
        }
        user.setRole(access.role());
        user.setActive(access.active());
        return userRepository.save(user);
    }

    @Override
    public void changePassword(Long id, PasswordChangeRequestDto request) {
        User user = getUserById(id);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password cannot exceed 72 UTF-8 bytes");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Override
    public void deleteUser(Long id) {
        User existingUser = getUserById(id);
        userRepository.delete(existingUser);
    }
}
