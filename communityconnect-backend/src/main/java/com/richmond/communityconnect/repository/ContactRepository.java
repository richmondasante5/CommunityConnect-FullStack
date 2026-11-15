
package com.richmond.communityconnect.repository;

import com.richmond.communityconnect.entity.Contact;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, Long> {
}
