package org.example.service;

import org.example.entity.User;
import org.example.dto.UserRequestDto;
import java.util.List;

public interface UserService {

    User createUser(UserRequestDto user);

    User getUserById(Long id);

    User getUserByUsername(String username);

    List<User> getAllUsers();

    User updateUser(Long id, UserRequestDto user);

    void deleteUser(Long id);
}

