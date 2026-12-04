package com.richmond.communityconnect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String description,
        @NotBlank @Size(max = 150) String contactName,
        @Size(max = 20) String phoneNumber,
        @Email @Size(max = 255) String email,
        @Size(max = 255) String address
) {}
