package org.example.service;

import org.example.entity.User;
import org.example.dto.PasswordChangeRequestDto;
import org.example.dto.UserAccessUpdateRequestDto;
import org.example.dto.UserProfileUpdateRequestDto;
import java.util.List;

public interface UserService {

    User getUserById(Long id);

    User getUserByUsername(String username);

    List<User> getAllUsers();

    User updateUser(Long id, UserProfileUpdateRequestDto user);

    User updateAccess(Long id, UserAccessUpdateRequestDto access);

    void changePassword(Long id, PasswordChangeRequestDto request);

    void deleteUser(Long id);
}
