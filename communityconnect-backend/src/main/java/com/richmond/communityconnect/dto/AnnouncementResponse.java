package com.richmond.communityconnect.dto;

import com.richmond.communityconnect.entity.Announcement;
import com.richmond.communityconnect.entity.ModerationStatus;
import com.richmond.communityconnect.entity.PublicationStatus;

import java.time.OffsetDateTime;

public record AnnouncementResponse(
        Long id,
        String title,
        String description,
        PublicationStatus status,
        ModerationStatus moderationStatus,
        Long authorId,
        String authorName,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static AnnouncementResponse from(Announcement announcement) {
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getDescription(),
                announcement.getStatus(),
                announcement.getModerationStatus(),
                announcement.getCreatedBy().getId(),
                announcement.getCreatedBy().getFirstName() + " "
                        + announcement.getCreatedBy().getLastName(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt());
    }
}
