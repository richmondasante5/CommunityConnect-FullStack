package com.richmond.communityconnect.service;

import com.richmond.communityconnect.dto.ContactRequest;
import com.richmond.communityconnect.dto.ContactResponse;
import com.richmond.communityconnect.entity.Contact;
import com.richmond.communityconnect.exception.ResourceNotFoundException;
import com.richmond.communityconnect.repository.ContactRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ContactService {

    private final ContactRepository contactRepository;
    private final EntityManager entityManager;

    public ContactService(
            ContactRepository contactRepository, EntityManager entityManager) {
        this.contactRepository = contactRepository;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> list(String query) {
        return contactRepository.findAll(Sort.by(Sort.Direction.ASC, "title"))
                .stream()
                .filter(contact -> query == null || query.isBlank()
                        || contact.getTitle().toLowerCase(Locale.ROOT).contains(
                                query.trim().toLowerCase(Locale.ROOT))
                        || contact.getContactName().toLowerCase(Locale.ROOT).contains(
                                query.trim().toLowerCase(Locale.ROOT))
                        || contact.getDescription().toLowerCase(Locale.ROOT).contains(
                                query.trim().toLowerCase(Locale.ROOT)))
                .map(ContactResponse::from)
                .toList();
    }

    @Transactional
    public ContactResponse create(ContactRequest request) {
        Contact contact = new Contact(
                request.title().trim(),
                request.description().trim(),
                request.contactName().trim(),
                trimToNull(request.phoneNumber()),
                trimToNull(request.email()),
                trimToNull(request.address()));
        contactRepository.saveAndFlush(contact);
        entityManager.refresh(contact);
        return ContactResponse.from(contact);
    }

    @Transactional
    public ContactResponse update(Long id, ContactRequest request) {
        Contact contact = find(id);
        contact.setTitle(request.title().trim());
        contact.setDescription(request.description().trim());
        contact.setContactName(request.contactName().trim());
        contact.setPhoneNumber(trimToNull(request.phoneNumber()));
        contact.setEmail(trimToNull(request.email()));
        contact.setAddress(trimToNull(request.address()));
        return ContactResponse.from(contactRepository.save(contact));
    }

    @Transactional
    public void delete(Long id) {
        contactRepository.delete(find(id));
    }

    private Contact find(Long id) {
        return contactRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
