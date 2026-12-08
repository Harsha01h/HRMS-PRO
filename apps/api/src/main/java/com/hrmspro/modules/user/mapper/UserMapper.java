package com.hrmspro.modules.user.mapper;

import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.dto.UserResponse;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getPhone(),
            user.getRole(),
            user.getDepartment(),
            user.getDesignation(),
            user.getEmployeeId(),
            user.getStatus(),
            user.getProfilePicture(),
            user.getCreatedDate(),
            user.getUpdatedDate()
        );
    }
}

