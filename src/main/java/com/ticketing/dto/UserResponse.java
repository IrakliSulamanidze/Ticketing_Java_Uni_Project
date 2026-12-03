package com.ticketing.dto;

import com.ticketing.model.Role;
import com.ticketing.model.User;

public record UserResponse(Long id, String name, String email, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
