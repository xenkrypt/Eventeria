package com.eventeria.common.security;

import com.eventeria.auth.entity.Role;
import java.util.UUID;

public record AuthenticatedUser(UUID id, String email, Role role) {}
