package com.richmond.communityconnect.service;

import com.richmond.communityconnect.exception.ModerationUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiModerationServiceTests {

    @Test
    void sendsTitleAndDescriptionAndInterpretsFlaggedResponse() throws IOException {
        AtomicBoolean flagged = new AtomicBoolean(false);
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/moderations", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));
            byte[] response = ("{\"results\":[{\"flagged\":"
                    + flagged.get() + "}]}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();

        try {
            OpenAiModerationService moderation = new OpenAiModerationService(
                    true, "test-key", "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-moderation-model");

            assertTrue(moderation.isSafe(
                    "Neighborhood meeting", "Bring your questions for the council."));
            assertTrue(authorization.get().startsWith("Bearer "));
            assertTrue(requestBody.get().contains("\"model\":\"test-moderation-model\""));
            assertTrue(requestBody.get().contains("Neighborhood meeting"));
            assertTrue(requestBody.get().contains("Bring your questions for the council."));

            flagged.set(true);
            assertFalse(moderation.isSafe(
                    "Neighborhood meeting", "Bring your questions for the council."));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void treatsHttpErrorsAsModerationUnavailable() throws IOException {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/moderations", exchange -> {
            byte[] response = "{\"error\":{\"message\":\"Unauthorized\"}}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(401, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();

        try {
            OpenAiModerationService moderation = new OpenAiModerationService(
                    true, "test-key", "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-moderation-model");

            assertThrows(ModerationUnavailableException.class,
                    () -> moderation.isSafe("Neighborhood meeting", "Community event."));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void disabledModerationDoesNotCallOpenAi() throws IOException {
        AtomicBoolean requestReceived = new AtomicBoolean(false);
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/moderations", exchange -> {
            requestReceived.set(true);
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();

        try {
            OpenAiModerationService moderation = new OpenAiModerationService(
                    false, "test-key",
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    "test-moderation-model");

            assertThrows(ModerationUnavailableException.class,
                    () -> moderation.isSafe("Neighborhood meeting", "Community event."));
            assertFalse(requestReceived.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void missingApiKeyKeepsModerationUnavailable() {
        OpenAiModerationService moderation = new OpenAiModerationService(
                true, "", "http://127.0.0.1:1", "test-moderation-model");

        assertThrows(ModerationUnavailableException.class,
                () -> moderation.isSafe("Neighborhood meeting", "Community event."));
    }
}
