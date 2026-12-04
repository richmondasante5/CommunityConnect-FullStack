package com.richmond.communityconnect.service;

import com.richmond.communityconnect.dto.WasteScheduleRequest;
import com.richmond.communityconnect.dto.WasteScheduleResponse;
import com.richmond.communityconnect.entity.WasteSchedule;
import com.richmond.communityconnect.exception.ResourceNotFoundException;
import com.richmond.communityconnect.repository.WasteScheduleRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
public class WasteScheduleService {

    private final WasteScheduleRepository scheduleRepository;
    private final EntityManager entityManager;

    public WasteScheduleService(
            WasteScheduleRepository scheduleRepository,
            EntityManager entityManager) {
        this.scheduleRepository = scheduleRepository;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<WasteScheduleResponse> list(String query, boolean upcomingOnly) {
        List<WasteSchedule> schedules = upcomingOnly
                ? scheduleRepository
                    .findByCollectionDateGreaterThanEqualOrderByCollectionDateAsc(
                            LocalDate.now())
                : scheduleRepository.findAll(
                        Sort.by(Sort.Direction.ASC, "collectionDate"));
        return schedules.stream()
                .filter(schedule -> query == null || query.isBlank()
                        || schedule.getTitle().toLowerCase(Locale.ROOT).contains(
                                query.trim().toLowerCase(Locale.ROOT))
                        || schedule.getDescription().toLowerCase(Locale.ROOT).contains(
                                query.trim().toLowerCase(Locale.ROOT)))
                .map(WasteScheduleResponse::from)
                .toList();
    }

    @Transactional
    public WasteScheduleResponse create(WasteScheduleRequest request) {
        WasteSchedule schedule = new WasteSchedule(
                request.title().trim(),
                request.description().trim(),
                request.collectionDate());
        scheduleRepository.saveAndFlush(schedule);
        entityManager.refresh(schedule);
        return WasteScheduleResponse.from(schedule);
    }

    @Transactional
    public WasteScheduleResponse update(Long id, WasteScheduleRequest request) {
        WasteSchedule schedule = find(id);
        schedule.setTitle(request.title().trim());
        schedule.setDescription(request.description().trim());
        schedule.setCollectionDate(request.collectionDate());
        return WasteScheduleResponse.from(scheduleRepository.save(schedule));
    }

    @Transactional
    public void delete(Long id) {
        scheduleRepository.delete(find(id));
    }

    private WasteSchedule find(Long id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Waste schedule not found"));
    }
}
