package com.richmond.communityconnect.service;

import com.richmond.communityconnect.dto.AnnouncementRequest;
import com.richmond.communityconnect.dto.AnnouncementResponse;
import com.richmond.communityconnect.entity.Announcement;
import com.richmond.communityconnect.entity.ModerationStatus;
import com.richmond.communityconnect.entity.PublicationStatus;
import com.richmond.communityconnect.entity.User;
import com.richmond.communityconnect.exception.ModerationUnavailableException;
import com.richmond.communityconnect.exception.ResourceNotFoundException;
import com.richmond.communityconnect.repository.AnnouncementRepository;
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
public class AnnouncementService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AnnouncementService.class);

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final TextModerationService moderationService;
    private final EntityManager entityManager;

    public AnnouncementService(
            AnnouncementRepository announcementRepository,
            UserRepository userRepository,
            TextModerationService moderationService,
            EntityManager entityManager) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
        this.moderationService = moderationService;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> published(String query) {
        return announcementRepository
                .findByStatusOrderByCreatedAtDesc(PublicationStatus.PUBLISHED)
                .stream()
                .filter(item -> matches(item.getTitle(), item.getDescription(), query))
                .map(AnnouncementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> mine(String email) {
        User user = requireUser(email);
        return announcementRepository.findByCreatedByIdOrderByCreatedAtDesc(user.getId())
                .stream().map(AnnouncementResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> allForAdmin() {
        return announcementRepository.findAll()
                .stream().map(AnnouncementResponse::from).toList();
    }

    @Transactional
    public AnnouncementResponse submit(String email, AnnouncementRequest request) {
        Announcement announcement = new Announcement(
                request.title().trim(), request.description().trim(),
                requireUser(email));
        moderate(announcement);
        announcementRepository.saveAndFlush(announcement);
        entityManager.refresh(announcement);
        return AnnouncementResponse.from(announcement);
    }

    @Transactional
    public AnnouncementResponse updateOwn(
            Long id, String email, AnnouncementRequest request) {
        Announcement item = requireAnnouncement(id);
        if (!item.getCreatedBy().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("You can only manage your own submissions");
        }
        item.setTitle(request.title().trim());
        item.setDescription(request.description().trim());
        item.setStatus(PublicationStatus.PENDING_REVIEW);
        item.setReviewedBy(null);
        item.setReviewedAt(null);
        moderate(item);
        announcementRepository.saveAndFlush(item);
        entityManager.refresh(item);
        return AnnouncementResponse.from(item);
    }

    @Transactional
    public void deleteOwn(Long id, String email) {
        Announcement item = requireAnnouncement(id);
        if (!item.getCreatedBy().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("You can only manage your own submissions");
        }
        announcementRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> pending() {
        return announcementRepository
                .findByStatusOrderByCreatedAtAsc(PublicationStatus.PENDING_REVIEW)
                .stream().map(AnnouncementResponse::from).toList();
    }

    @Transactional
    public AnnouncementResponse review(Long id, String reviewerEmail, boolean approve) {
        Announcement item = requireAnnouncement(id);
        item.setStatus(approve
                ? PublicationStatus.PUBLISHED : PublicationStatus.REJECTED);
        if (approve) {
            item.setModerationStatus(ModerationStatus.MANUALLY_APPROVED);
        }
        item.setReviewedBy(requireUser(reviewerEmail));
        item.setReviewedAt(OffsetDateTime.now());
        return AnnouncementResponse.from(announcementRepository.save(item));
    }

    @Transactional
    public AnnouncementResponse createByAdmin(
            String adminEmail, AnnouncementRequest request) {
        Announcement item = new Announcement(
                request.title().trim(), request.description().trim(),
                requireUser(adminEmail));
        publishAsAdmin(item, adminEmail);
        announcementRepository.saveAndFlush(item);
        entityManager.refresh(item);
        return AnnouncementResponse.from(item);
    }

    @Transactional
    public AnnouncementResponse updateByAdmin(
            Long id, String adminEmail, AnnouncementRequest request) {
        Announcement item = requireAnnouncement(id);
        item.setTitle(request.title().trim());
        item.setDescription(request.description().trim());
        publishAsAdmin(item, adminEmail);
        return AnnouncementResponse.from(announcementRepository.save(item));
    }

    @Transactional
    public void deleteByAdmin(Long id) {
        announcementRepository.delete(requireAnnouncement(id));
    }

    private void moderate(Announcement item) {
        try {
            boolean safe = moderationService.isSafe(
                    item.getTitle(), item.getDescription());
            item.setModerationStatus(safe
                    ? ModerationStatus.AI_APPROVED : ModerationStatus.FLAGGED);
            item.setStatus(safe
                    ? PublicationStatus.PUBLISHED
                    : PublicationStatus.PENDING_REVIEW);
        } catch (ModerationUnavailableException exception) {
            LOGGER.warn("Announcement moderation unavailable; keeping submission "
                    + "pending for admin review ({})", exception.getMessage());
            item.setModerationStatus(ModerationStatus.ERROR);
            item.setStatus(PublicationStatus.PENDING_REVIEW);
        }
    }

    private void publishAsAdmin(Announcement item, String adminEmail) {
        item.setStatus(PublicationStatus.PUBLISHED);
        item.setModerationStatus(ModerationStatus.MANUALLY_APPROVED);
        item.setReviewedBy(requireUser(adminEmail));
        item.setReviewedAt(OffsetDateTime.now());
    }

    private Announcement requireAnnouncement(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Announcement not found"));
    }

    private User requireUser(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private boolean matches(String title, String description, String query) {
        if (query == null || query.isBlank()) return true;
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        return title.toLowerCase(Locale.ROOT).contains(normalized)
                || description.toLowerCase(Locale.ROOT).contains(normalized);
    }
}
