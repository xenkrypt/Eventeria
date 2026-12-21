package com.eventeria.auth.dto;

public record AuthResponse(String token, UserResponse user) {}
