package com.richmond.communityconnect.service;

import com.richmond.communityconnect.exception.ModerationUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;

import java.util.Map;

@Service
public class OpenAiModerationService implements TextModerationService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(OpenAiModerationService.class);

    private final RestClient restClient;
    private final boolean enabled;
    private final String apiKey;
    private final String model;

    public OpenAiModerationService(
            @Value("${app.moderation.enabled:true}") boolean enabled,
            @Value("${app.moderation.api-key:}") String apiKey,
            @Value("${app.moderation.base-url:https://api.openai.com}") String baseUrl,
            @Value("${app.moderation.model:omni-moderation-latest}") String model) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.enabled = enabled;
        this.apiKey = apiKey;
        this.model = model;
        LOGGER.info("AI moderation configuration: enabled={}, API_KEY present={}, model={}",
                enabled, !apiKey.isBlank(), model);
    }

    @Override
    public boolean isSafe(String title, String description) {
        if (!enabled) {
            LOGGER.info("AI moderation is disabled; submission requires manual review");
            throw new ModerationUnavailableException("AI moderation is disabled");
        }
        if (apiKey.isBlank()) {
            LOGGER.warn("AI moderation unavailable because API_KEY is missing");
            throw new ModerationUnavailableException(
                    "AI moderation is not configured");
        }
        try {
            JsonNode response = restClient.post()
                    .uri("/v1/moderations")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(Map.of(
                            "model", model,
                            "input", title + "\n\n" + description))
                    .retrieve()
                    .body(JsonNode.class);
            JsonNode flagged = response == null
                    ? null : response.path("results").path(0).get("flagged");
            if (flagged == null || !flagged.isBoolean()) {
                LOGGER.warn("AI moderation response did not contain a boolean "
                        + "results[0].flagged value (model={})", model);
                throw new ModerationUnavailableException(
                        "AI moderation returned an invalid response");
            }
            return !flagged.booleanValue();
        } catch (RestClientResponseException exception) {
            LOGGER.warn("AI moderation endpoint returned HTTP {} (model={})",
                    exception.getStatusCode().value(), model);
            throw new ModerationUnavailableException(
                    "AI moderation request failed", exception);
        } catch (RestClientException exception) {
            LOGGER.warn("AI moderation request failed before a successful response ({})",
                    exception.getClass().getSimpleName());
            throw new ModerationUnavailableException(
                    "AI moderation request failed", exception);
        }
    }
}
