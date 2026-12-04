package com.richmond.communityconnect.controller;

import com.richmond.communityconnect.dto.EventRequest;
import com.richmond.communityconnect.dto.EventResponse;
import com.richmond.communityconnect.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public List<EventResponse> published(@RequestParam(required = false) String q) {
        return eventService.published(q);
    }

    @GetMapping("/mine")
    public List<EventResponse> mine(Authentication authentication) {
        return eventService.mine(authentication.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse submit(
            Authentication authentication,
            @Valid @RequestBody EventRequest request) {
        return eventService.submit(authentication.getName(), request);
    }

    @PutMapping("/{id}")
    public EventResponse updateOwn(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody EventRequest request) {
        return eventService.updateOwn(id, authentication.getName(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOwn(@PathVariable Long id, Authentication authentication) {
        eventService.deleteOwn(id, authentication.getName());
    }
}
