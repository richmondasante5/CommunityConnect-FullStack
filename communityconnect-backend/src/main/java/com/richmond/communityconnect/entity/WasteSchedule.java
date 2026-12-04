
package com.richmond.communityconnect.entity;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "waste_schedules")
public class WasteSchedule extends CommunityItem {

    @Column(name = "collection_date", nullable = false)
    private LocalDate collectionDate;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    @ColumnDefault("CURRENT_TIMESTAMP")
    private OffsetDateTime createdAt;

    protected WasteSchedule() {}

    public WasteSchedule(String title, String description,
                         LocalDate collectionDate) {
        super(title, description);
        this.collectionDate = collectionDate;
    }

    public LocalDate getCollectionDate() {
        return collectionDate;
    }

    public void setCollectionDate(LocalDate collectionDate) {
        this.collectionDate = collectionDate;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
