package com.hrmspro.modules.user.service;

import com.hrmspro.modules.user.dto.UserResponse;
import com.hrmspro.modules.user.mapper.UserMapper;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public List<UserResponse> listUsers() {
        return userRepository.findAll().stream().map(userMapper::toResponse).toList();
    }

    public UserResponse getUser(UUID id) {
        return userRepository.findById(id)
            .map(userMapper::toResponse)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
    }

    public UserResponse currentUser(AuthUserPrincipal principal) {
        return userMapper.toResponse(principal.getUser());
    }
}

