
package com.richmond.communityconnect.repository;

import com.richmond.communityconnect.entity.Announcement;
import com.richmond.communityconnect.entity.PublicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    List<Announcement> findByStatusOrderByCreatedAtDesc(PublicationStatus status);

    List<Announcement> findByCreatedByIdOrderByCreatedAtDesc(Long userId);

    List<Announcement> findByStatusOrderByCreatedAtAsc(PublicationStatus status);
}
