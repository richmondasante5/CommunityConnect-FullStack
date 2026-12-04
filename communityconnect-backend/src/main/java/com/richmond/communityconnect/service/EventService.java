package com.richmond.communityconnect.service;

import com.richmond.communityconnect.dto.EventRequest;
import com.richmond.communityconnect.dto.EventResponse;
import com.richmond.communityconnect.entity.Event;
import com.richmond.communityconnect.entity.ModerationStatus;
import com.richmond.communityconnect.entity.PublicationStatus;
import com.richmond.communityconnect.entity.User;
import com.richmond.communityconnect.exception.InvalidRequestException;
import com.richmond.communityconnect.exception.ModerationUnavailableException;
import com.richmond.communityconnect.exception.ResourceNotFoundException;
import com.richmond.communityconnect.repository.EventRepository;
import com.richmond.communityconnect.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class EventService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(EventService.class);

    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final TextModerationService moderationService;
    private final EntityManager entityManager;

    public EventService(
            EventRepository eventRepository,
            UserRepository userRepository,
            TextModerationService moderationService,
            EntityManager entityManager) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
        this.moderationService = moderationService;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> published(String query) {
        return eventRepository.findByStatusOrderByStartsAtAsc(
                        PublicationStatus.PUBLISHED)
                .stream()
                .filter(item -> matches(item.getTitle(), item.getDescription(),
                        item.getEventLocation(), query))
                .map(EventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> mine(String email) {
        User user = requireUser(email);
        return eventRepository.findByCreatedByIdOrderByCreatedAtDesc(user.getId())
                .stream().map(EventResponse::from).toList();
    }

    @Transactional
    public EventResponse submit(String email, EventRequest request) {
        validateDates(request);
        Event event = new Event(
                request.title().trim(),
                request.description().trim(),
                request.eventLocation().trim(),
                request.startsAt(),
                request.endsAt(),
                requireUser(email));
        moderate(event);
        eventRepository.saveAndFlush(event);
        entityManager.refresh(event);
        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse updateOwn(Long id, String email, EventRequest request) {
        validateDates(request);
        Event event = requireEvent(id);
        if (!event.getCreatedBy().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("You can only manage your own submissions");
        }
        apply(event, request);
        event.setStatus(PublicationStatus.PENDING_REVIEW);
        event.setReviewedBy(null);
        event.setReviewedAt(null);
        moderate(event);
        eventRepository.saveAndFlush(event);
        entityManager.refresh(event);
        return EventResponse.from(event);
    }

    @Transactional
    public void deleteOwn(Long id, String email) {
        Event event = requireEvent(id);
        if (!event.getCreatedBy().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("You can only manage your own submissions");
        }
        eventRepository.delete(event);
    }

    @Transactional(readOnly = true)
    public List<EventResponse> pending() {
        return eventRepository.findByStatusOrderByCreatedAtAsc(
                        PublicationStatus.PENDING_REVIEW)
                .stream().map(EventResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> allForAdmin() {
        return eventRepository.findAll()
                .stream().map(EventResponse::from).toList();
    }

    @Transactional
    public EventResponse review(Long id, String reviewerEmail, boolean approve) {
        Event event = requireEvent(id);
        event.setStatus(approve
                ? PublicationStatus.PUBLISHED : PublicationStatus.REJECTED);
        if (approve) {
            event.setModerationStatus(ModerationStatus.MANUALLY_APPROVED);
        }
        event.setReviewedBy(requireUser(reviewerEmail));
        event.setReviewedAt(OffsetDateTime.now());
        eventRepository.saveAndFlush(event);
        entityManager.refresh(event);
        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse createByAdmin(String adminEmail, EventRequest request) {
        validateDates(request);
        Event event = new Event(
                request.title().trim(), request.description().trim(),
                request.eventLocation().trim(), request.startsAt(), request.endsAt(),
                requireUser(adminEmail));
        publishAsAdmin(event, adminEmail);
        eventRepository.saveAndFlush(event);
        entityManager.refresh(event);
        return EventResponse.from(event);
    }

    @Transactional
    public EventResponse updateByAdmin(
            Long id, String adminEmail, EventRequest request) {
        validateDates(request);
        Event event = requireEvent(id);
        apply(event, request);
        publishAsAdmin(event, adminEmail);
        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public void deleteByAdmin(Long id) {
        eventRepository.delete(requireEvent(id));
    }

    private void moderate(Event event) {
        try {
            boolean safe = moderationService.isSafe(
                    event.getTitle(), event.getDescription());
            event.setModerationStatus(safe
                    ? ModerationStatus.AI_APPROVED : ModerationStatus.FLAGGED);
            event.setStatus(safe
                    ? PublicationStatus.PUBLISHED
                    : PublicationStatus.PENDING_REVIEW);
        } catch (ModerationUnavailableException exception) {
            LOGGER.warn("Event moderation unavailable; keeping submission pending "
                    + "for admin review ({})", exception.getMessage());
            event.setModerationStatus(ModerationStatus.ERROR);
            event.setStatus(PublicationStatus.PENDING_REVIEW);
        }
    }

    private void publishAsAdmin(Event event, String adminEmail) {
        event.setStatus(PublicationStatus.PUBLISHED);
        event.setModerationStatus(ModerationStatus.MANUALLY_APPROVED);
        event.setReviewedBy(requireUser(adminEmail));
        event.setReviewedAt(OffsetDateTime.now());
    }

    private void apply(Event event, EventRequest request) {
        event.setTitle(request.title().trim());
        event.setDescription(request.description().trim());
        event.setEventLocation(request.eventLocation().trim());
        event.setStartsAt(request.startsAt());
        event.setEndsAt(request.endsAt());
    }

    private void validateDates(EventRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new InvalidRequestException(
                    "Event end time must be after its start time");
        }
    }

    private Event requireEvent(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    private User requireUser(String email) {
        return userRepository.findByEmailIgnoreCase(
                        email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private boolean matches(
            String title, String description, String location, String query) {
        if (query == null || query.isBlank()) return true;
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return title.toLowerCase(Locale.ROOT).contains(normalized)
                || description.toLowerCase(Locale.ROOT).contains(normalized)
                || location.toLowerCase(Locale.ROOT).contains(normalized);
    }
}
