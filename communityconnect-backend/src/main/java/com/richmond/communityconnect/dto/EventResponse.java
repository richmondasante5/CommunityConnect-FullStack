package com.richmond.communityconnect.dto;

import com.richmond.communityconnect.entity.Event;
import com.richmond.communityconnect.entity.ModerationStatus;
import com.richmond.communityconnect.entity.PublicationStatus;

import java.time.OffsetDateTime;

public record EventResponse(
        Long id,
        String title,
        String description,
        String eventLocation,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        PublicationStatus status,
        ModerationStatus moderationStatus,
        Long authorId,
        String authorName,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getEventLocation(),
                event.getStartsAt(),
                event.getEndsAt(),
                event.getStatus(),
                event.getModerationStatus(),
                event.getCreatedBy().getId(),
                event.getCreatedBy().getFirstName() + " "
                        + event.getCreatedBy().getLastName(),
                event.getCreatedAt(),
                event.getUpdatedAt());
    }
}
