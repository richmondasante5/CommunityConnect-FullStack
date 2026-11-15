
package com.richmond.communityconnect.dto;

import com.richmond.communityconnect.entity.UserRole;
import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String phoneNumber,
        UserRole role,
        OffsetDateTime createdAt
) {}
