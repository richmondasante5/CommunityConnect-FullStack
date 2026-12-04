package com.richmond.communityconnect.dto;

import com.richmond.communityconnect.entity.WasteSchedule;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record WasteScheduleResponse(
        Long id,
        String title,
        String description,
        LocalDate collectionDate,
        OffsetDateTime createdAt
) {
    public static WasteScheduleResponse from(WasteSchedule schedule) {
        return new WasteScheduleResponse(
                schedule.getId(),
                schedule.getTitle(),
                schedule.getDescription(),
                schedule.getCollectionDate(),
                schedule.getCreatedAt());
    }
}
