package com.richmond.communityconnect.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UserResponse user
) {}
