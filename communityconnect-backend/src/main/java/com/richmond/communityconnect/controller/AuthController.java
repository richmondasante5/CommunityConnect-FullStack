
package com.richmond.communityconnect.controller;

import com.richmond.communityconnect.dto.RegisterRequest;
import com.richmond.communityconnect.dto.AuthResponse;
import com.richmond.communityconnect.dto.LoginRequest;
import com.richmond.communityconnect.dto.UserResponse;
import com.richmond.communityconnect.service.AuthService;
import com.richmond.communityconnect.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    public AuthController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        UserResponse response = userService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse currentUser(Authentication authentication) {
        return userService.getUserByEmail(authentication.getName());
    }
}
