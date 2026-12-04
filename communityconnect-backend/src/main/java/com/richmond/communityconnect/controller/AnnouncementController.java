package com.richmond.communityconnect.controller;

import com.richmond.communityconnect.dto.AnnouncementRequest;
import com.richmond.communityconnect.dto.AnnouncementResponse;
import com.richmond.communityconnect.service.AnnouncementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public List<AnnouncementResponse> published(
            @RequestParam(required = false) String q) {
        return announcementService.published(q);
    }

    @GetMapping("/mine")
    public List<AnnouncementResponse> mine(Authentication authentication) {
        return announcementService.mine(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementResponse submit(
            Authentication authentication,
            @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.submit(authentication.getName(), request);
    }

    @PutMapping("/{id}")
    public AnnouncementResponse updateOwn(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody AnnouncementRequest request) {
        return announcementService.updateOwn(id, authentication.getName(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOwn(@PathVariable Long id, Authentication authentication) {
        announcementService.deleteOwn(id, authentication.getName());
    }
}
