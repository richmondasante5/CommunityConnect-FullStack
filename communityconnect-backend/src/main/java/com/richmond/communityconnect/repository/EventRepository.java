
package com.richmond.communityconnect.repository;

import com.richmond.communityconnect.entity.Event;
import com.richmond.communityconnect.entity.PublicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByStatusOrderByStartsAtAsc(PublicationStatus status);

    List<Event> findByCreatedByIdOrderByCreatedAtDesc(Long userId);

    List<Event> findByStatusOrderByCreatedAtAsc(PublicationStatus status);
}
