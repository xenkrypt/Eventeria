package com.eventeria.auth.dto;

import com.eventeria.auth.entity.Role;
import com.eventeria.auth.entity.User;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String name, String email, Role role, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getCreatedAt());
    }
}
