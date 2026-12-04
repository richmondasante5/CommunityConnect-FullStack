
package com.richmond.communityconnect.config;

import com.richmond.communityconnect.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {

        return http
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/announcements",
                                "/api/events", "/api/contacts",
                                "/api/waste-schedules").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/announcements/**",
                                "/api/events/**").hasRole("RESIDENT")
                        .requestMatchers(HttpMethod.PUT, "/api/announcements/**",
                                "/api/events/**").hasRole("RESIDENT")
                        .requestMatchers(HttpMethod.DELETE, "/api/announcements/**",
                                "/api/events/**").hasRole("RESIDENT")
                        .requestMatchers(HttpMethod.POST, "/api/contacts/**",
                                "/api/waste-schedules/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/contacts/**",
                                "/api/waste-schedules/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/contacts/**",
                                "/api/waste-schedules/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED))
                        .accessDeniedHandler((request, response, exception) ->
                                response.sendError(HttpServletResponse.SC_FORBIDDEN)))
                .addFilterBefore(jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
