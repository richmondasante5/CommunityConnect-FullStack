
package com.richmond.communityconnect.entity;

import org.hibernate.annotations.ColumnDefault;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "contacts")
public class Contact extends CommunityItem {

    @Column(name = "contact_name", nullable = false, length = 150)
    private String contactName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(length = 255)
    private String email;

    @Column(length = 255)
    private String address;

    @Column(name = "created_at", nullable = false,
            insertable = false, updatable = false)
    @ColumnDefault("CURRENT_TIMESTAMP")
    private OffsetDateTime createdAt;

    protected Contact() {
    }

    public Contact(String title, String description, String contactName,
                   String phoneNumber, String email, String address) {
        super(title, description);
        this.contactName = contactName;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
    }

    public String getContactName() {
        return contactName;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
