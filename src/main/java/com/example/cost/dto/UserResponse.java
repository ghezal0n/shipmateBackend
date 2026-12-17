package com.example.cost.dto;

import com.example.cost.entity.User;

/** What the API exposes about a user. Never includes the password hash. */
public record UserResponse(Long id, String email, String username, String role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }
}
