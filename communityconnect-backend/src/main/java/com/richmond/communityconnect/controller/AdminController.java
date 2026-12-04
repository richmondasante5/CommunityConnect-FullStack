package com.richmond.communityconnect.controller;

import com.richmond.communityconnect.dto.*;
import com.richmond.communityconnect.service.AnnouncementService;
import com.richmond.communityconnect.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AnnouncementService announcementService;
    private final EventService eventService;

    public AdminController(
            AnnouncementService announcementService,
            EventService eventService) {
        this.announcementService = announcementService;
        this.eventService = eventService;
    }

    @GetMapping("/announcements/pending")
    public List<AnnouncementResponse> pendingAnnouncements() {
        return announcementService.pending();
    }

    @GetMapping("/announcements")
    public List<AnnouncementResponse> allAnnouncements() {
        return announcementService.allForAdmin();
    }

    @PostMapping("/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementResponse createAnnouncement(
            Authentication authentication,
            @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.createByAdmin(
                authentication.getName(), request);
    }

    @PutMapping("/announcements/{id}")
    public AnnouncementResponse updateAnnouncement(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.updateByAdmin(
                id, authentication.getName(), request);
    }

    @DeleteMapping("/announcements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteByAdmin(id);
    }

    @PostMapping("/announcements/{id}/approve")
    public AnnouncementResponse approveAnnouncement(
            @PathVariable Long id, Authentication authentication) {
        return announcementService.review(id, authentication.getName(), true);
    }

    @PostMapping("/announcements/{id}/reject")
    public AnnouncementResponse rejectAnnouncement(
            @PathVariable Long id, Authentication authentication) {
        return announcementService.review(id, authentication.getName(), false);
    }

    @GetMapping("/events/pending")
    public List<EventResponse> pendingEvents() {
        return eventService.pending();
    }

    @GetMapping("/events")
    public List<EventResponse> allEvents() {
        return eventService.allForAdmin();
    }

    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(
            Authentication authentication,
            @Valid @RequestBody EventRequest request) {
        return eventService.createByAdmin(authentication.getName(), request);
    }

    @PutMapping("/events/{id}")
    public EventResponse updateEvent(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody EventRequest request) {
        return eventService.updateByAdmin(id, authentication.getName(), request);
    }

    @DeleteMapping("/events/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(@PathVariable Long id) {
        eventService.deleteByAdmin(id);
    }

    @PostMapping("/events/{id}/approve")
    public EventResponse approveEvent(
            @PathVariable Long id, Authentication authentication) {
        return eventService.review(id, authentication.getName(), true);
    }

    @PostMapping("/events/{id}/reject")
    public EventResponse rejectEvent(
            @PathVariable Long id, Authentication authentication) {
        return eventService.review(id, authentication.getName(), false);
    }
}
