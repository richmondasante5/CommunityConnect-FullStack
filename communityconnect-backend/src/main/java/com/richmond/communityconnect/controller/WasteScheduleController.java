package com.richmond.communityconnect.controller;

import com.richmond.communityconnect.dto.WasteScheduleRequest;
import com.richmond.communityconnect.dto.WasteScheduleResponse;
import com.richmond.communityconnect.service.WasteScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/waste-schedules")
public class WasteScheduleController {

    private final WasteScheduleService scheduleService;

    public WasteScheduleController(WasteScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping
    public List<WasteScheduleResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "true") boolean upcomingOnly) {
        return scheduleService.list(q, upcomingOnly);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WasteScheduleResponse create(
            @Valid @RequestBody WasteScheduleRequest request) {
        return scheduleService.create(request);
    }

    @PutMapping("/{id}")
    public WasteScheduleResponse update(
            @PathVariable Long id,
            @Valid @RequestBody WasteScheduleRequest request) {
        return scheduleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        scheduleService.delete(id);
    }
}
