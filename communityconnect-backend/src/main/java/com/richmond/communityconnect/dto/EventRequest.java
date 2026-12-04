package com.richmond.communityconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record EventRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String description,
        @NotBlank @Size(max = 255) String eventLocation,
        @NotNull OffsetDateTime startsAt,
        @NotNull OffsetDateTime endsAt
) {}
