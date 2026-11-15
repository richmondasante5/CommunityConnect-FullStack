
package com.richmond.communityconnect.service;

import com.richmond.communityconnect.dto.RegisterRequest;
import com.richmond.communityconnect.dto.UserResponse;
import com.richmond.communityconnect.entity.User;
import com.richmond.communityconnect.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntityManager entityManager;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       EntityManager entityManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.entityManager = entityManager;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }

        User user = new User(
                request.firstName().trim(),
                request.lastName().trim(),
                email,
                request.phoneNumber(),
                passwordEncoder.encode(request.password())
        );

        try {
            user = userRepository.saveAndFlush(user);

            // Reload database-generated fields, including createdAt.
            entityManager.refresh(user);

        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException(
                    "User registration conflicts with existing data",
                    ex
            );
        }

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.getCreatedAt()
        );
    }


    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.getRole(),
                user.getCreatedAt()
        );
    }

}
