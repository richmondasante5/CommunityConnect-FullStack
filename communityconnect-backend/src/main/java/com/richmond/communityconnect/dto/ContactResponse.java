package com.richmond.communityconnect.dto;

import com.richmond.communityconnect.entity.Contact;

import java.time.OffsetDateTime;

public record ContactResponse(
        Long id,
        String title,
        String description,
        String contactName,
        String phoneNumber,
        String email,
        String address,
        OffsetDateTime createdAt
) {
    public static ContactResponse from(Contact contact) {
        return new ContactResponse(
                contact.getId(),
                contact.getTitle(),
                contact.getDescription(),
                contact.getContactName(),
                contact.getPhoneNumber(),
                contact.getEmail(),
                contact.getAddress(),
                contact.getCreatedAt());
    }
}
