package com.richmond.communityconnect;

import com.richmond.communityconnect.entity.User;
import com.richmond.communityconnect.entity.UserRole;
import com.richmond.communityconnect.exception.ModerationUnavailableException;
import com.richmond.communityconnect.repository.AnnouncementRepository;
import com.richmond.communityconnect.repository.ContactRepository;
import com.richmond.communityconnect.repository.EventRepository;
import com.richmond.communityconnect.repository.UserRepository;
import com.richmond.communityconnect.repository.WasteScheduleRepository;
import com.richmond.communityconnect.service.TextModerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.ObjectMapper;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@SpringBootTest
@AutoConfigureMockMvc
class CommunityConnectApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private ContactRepository contactRepository;

    @Autowired
    private WasteScheduleRepository wasteScheduleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TextModerationService moderationService;

    @BeforeEach
    void clearUsers() {
        doThrow(new ModerationUnavailableException("Moderation unavailable in test"))
                .when(moderationService).isSafe(anyString(), anyString());
        announcementRepository.deleteAll();
        eventRepository.deleteAll();
        contactRepository.deleteAll();
        wasteScheduleRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void announcementModerationControlsPublicationAndRunsAgainOnEdit() throws Exception {
        String residentToken = registerAndLogin("moderation-resident@example.test");
        doReturn(true).when(moderationService)
                .isSafe("Neighborhood clean-up", "Meet at the park Saturday.");

        MvcResult safeSubmission = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Neighborhood clean-up","description":"Meet at the park Saturday."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.moderationStatus").value("AI_APPROVED"))
                .andReturn();
        long safeId = idFrom(safeSubmission);
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        doReturn(false).when(moderationService)
                .isSafe("Review this update", "Content requiring a human review.");
        MvcResult flaggedSubmission = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Review this update","description":"Content requiring a human review."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.moderationStatus").value("FLAGGED"))
                .andReturn();
        long flaggedId = idFrom(flaggedSubmission);

        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(safeId));
        String adminToken = createAdminAndLogin();
        mockMvc.perform(get("/api/admin/announcements/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(flaggedId))
                .andExpect(jsonPath("$[0].status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$[0].moderationStatus").value("FLAGGED"));
        mockMvc.perform(post("/api/admin/announcements/{id}/approve", flaggedId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.moderationStatus").value("MANUALLY_APPROVED"));
        mockMvc.perform(get("/api/admin/announcements/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        doReturn(true).when(moderationService)
                .isSafe("Reviewed and cleared", "This edited copy is safe.");
        mockMvc.perform(put("/api/announcements/{id}", flaggedId)
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Reviewed and cleared","description":"This edited copy is safe."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.moderationStatus").value("AI_APPROVED"));

        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        verify(moderationService).isSafe("Neighborhood clean-up", "Meet at the park Saturday.");
        verify(moderationService).isSafe("Review this update", "Content requiring a human review.");
        verify(moderationService).isSafe("Reviewed and cleared", "This edited copy is safe.");
    }

    @Test
    void eventModerationFailureStaysPrivateAndResidentEditIsRemoderated() throws Exception {
        String residentToken = registerAndLogin("event-moderation@example.test");
        doReturn(false).when(moderationService)
                .isSafe("Community gathering", "Bring a dish to share.");

        MvcResult flaggedEvent = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Community gathering","description":"Bring a dish to share.","eventLocation":"Town hall","startsAt":"2030-07-14T10:00:00Z","endsAt":"2030-07-14T12:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.moderationStatus").value("FLAGGED"))
                .andReturn();
        long eventId = idFrom(flaggedEvent);

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        String adminToken = createAdminAndLogin();
        mockMvc.perform(get("/api/admin/events/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].moderationStatus").value("FLAGGED"));
        mockMvc.perform(post("/api/admin/events/{id}/reject", eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(get("/api/admin/events/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        doReturn(true).when(moderationService)
                .isSafe("Community gathering", "Updated safe event details.");
        mockMvc.perform(put("/api/events/{id}", eventId)
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Community gathering","description":"Updated safe event details.","eventLocation":"Town hall","startsAt":"2030-07-14T10:00:00Z","endsAt":"2030-07-14T12:00:00Z"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.moderationStatus").value("AI_APPROVED"));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(eventId));
        verify(moderationService).isSafe("Community gathering", "Bring a dish to share.");
        verify(moderationService).isSafe("Community gathering", "Updated safe event details.");
    }

    @Test
    void residentCanSubmitAndTrackModerationAndAdminCanApprove() throws Exception {
        String residentToken = registerAndLogin("resident@example.test");
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        MvcResult submitted = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Block clean-up","description":"Meet at the park Saturday."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.moderationStatus").value("ERROR"))
                .andReturn();
        long announcementId = objectMapper.readTree(
                submitted.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/announcements/mine")
                        .header("Authorization", "Bearer " + residentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/admin/announcements/pending")
                        .header("Authorization", "Bearer " + residentToken))
                .andExpect(status().isForbidden());

        String otherResident = registerAndLogin("other@example.test");
        mockMvc.perform(put("/api/announcements/{id}", announcementId)
                        .header("Authorization", "Bearer " + otherResident)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Changed title","description":"Changed description"}
                                """))
                .andExpect(status().isForbidden());

        String adminToken = createAdminAndLogin();
        mockMvc.perform(post("/api/admin/announcements/{id}/approve", announcementId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.moderationStatus").value("MANUALLY_APPROVED"));
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        MvcResult rejected = mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Needs review","description":"Awaiting a decision."}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long rejectedId = idFrom(rejected);
        mockMvc.perform(post("/api/admin/announcements/{id}/reject", rejectedId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void authenticationAndAdminResourceCrudAreRoleProtected() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"New","lastName":"Neighbor","email":"new@example.test","password":"ResidentPass123!"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("RESIDENT"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/api/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Town Hall","description":"Community office","contactName":"Front desk"}
                                """))
                .andExpect(status().isUnauthorized());

        String residentToken = login("new@example.test");
        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Invalid event","description":"Wrong time","eventLocation":"Park","startsAt":"2026-01-02T12:00:00Z","endsAt":"2026-01-02T11:00:00Z"}
                                """))
                .andExpect(status().isBadRequest());

        String adminToken = createAdminAndLogin();
        mockMvc.perform(post("/api/contacts")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Town Hall","description":"Community office","contactName":"Front desk","email":"hello@example.test"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contactName").value("Front desk"))
                .andDo(result -> {
                    long id = idFrom(result);
                    mockMvc.perform(put("/api/contacts/{id}", id)
                                    .header("Authorization", "Bearer " + adminToken)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"title":"Town Hall","description":"Updated office details","contactName":"Information desk"}
                                            """))
                            .andExpect(status().isOk())
                            .andExpect(jsonPath("$.contactName").value("Information desk"));
                    mockMvc.perform(delete("/api/contacts/{id}", id)
                                    .header("Authorization", "Bearer " + adminToken))
                            .andExpect(status().isNoContent());
                });
        mockMvc.perform(get("/api/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/waste-schedules")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Recycling pickup","description":"Blue bin collection","collectionDate":"2030-07-14"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.collectionDate").value("2030-07-14"))
                .andDo(result -> {
                    long id = idFrom(result);
                    mockMvc.perform(put("/api/waste-schedules/{id}", id)
                                    .header("Authorization", "Bearer " + adminToken)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"title":"Recycling pickup","description":"Updated collection instructions","collectionDate":"2030-07-21"}
                                            """))
                            .andExpect(status().isOk())
                            .andExpect(jsonPath("$.collectionDate").value("2030-07-21"));
                    mockMvc.perform(delete("/api/waste-schedules/{id}", id)
                                    .header("Authorization", "Bearer " + adminToken))
                            .andExpect(status().isNoContent());
                });

        MvcResult adminAnnouncement = mockMvc.perform(post("/api/admin/announcements")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Office hours","description":"The community office is open weekdays."}
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long announcementId = idFrom(adminAnnouncement);
        mockMvc.perform(put("/api/admin/announcements/{id}", announcementId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Updated office hours","description":"The office is open Monday through Friday."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated office hours"));
        mockMvc.perform(delete("/api/admin/announcements/{id}", announcementId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        MvcResult residentEvent = mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Garden day","description":"Plant native flowers together.","eventLocation":"Community garden","startsAt":"2030-07-14T10:00:00Z","endsAt":"2030-07-14T12:00:00Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.moderationStatus").value("ERROR"))
                .andReturn();
        long eventId = idFrom(residentEvent);
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(put("/api/events/{id}", eventId)
                        .header("Authorization", "Bearer " + residentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Garden morning","description":"Bring gloves and water.","eventLocation":"Community garden","startsAt":"2030-07-14T10:00:00Z","endsAt":"2030-07-14T12:00:00Z"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Garden morning"));
        mockMvc.perform(post("/api/admin/events/{id}/approve", eventId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("MANUALLY_APPROVED"));
        mockMvc.perform(delete("/api/events/{id}", eventId)
                        .header("Authorization", "Bearer " + residentToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void privateAndAdminRoutesRejectUnauthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/announcements/mine"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/events/pending"))
                .andExpect(status().isUnauthorized());
    }

    private String registerAndLogin(String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Test","lastName":"Resident","email":"%s","password":"ResidentPass123!"}
                                """.formatted(email)))
                .andExpect(status().isCreated());
        return login(email);
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"ResidentPass123!"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(body);
        assertTrue(matcher.find(), "Login response should contain an access token");
        return matcher.group(1);
    }

    private String createAdminAndLogin() throws Exception {
        User admin = new User(
                "Test", "Admin", "admin@example.test", null,
                passwordEncoder.encode("ResidentPass123!"));
        admin.setRole(UserRole.ADMIN);
        userRepository.saveAndFlush(admin);
        return login("admin@example.test");
    }

    private long idFrom(org.springframework.test.web.servlet.MvcResult result)
            throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }
}
