
package com.richmond.communityconnect.repository;

import com.richmond.communityconnect.entity.WasteSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface WasteScheduleRepository extends JpaRepository<WasteSchedule, Long> {

    List<WasteSchedule> findByCollectionDateGreaterThanEqualOrderByCollectionDateAsc(
            LocalDate date);
}
