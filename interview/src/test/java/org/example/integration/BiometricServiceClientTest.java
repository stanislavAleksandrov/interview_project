package org.example.integration;


import org.example.MockHttpServer;
import org.example.integration.dto.FaceMatchRequest;
import org.example.integration.dto.FaceMatchResponse;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class BiometricServiceClientTest {

    private static FaceMatchRequest sampleRequest() {
        return FaceMatchRequest.builder()
                .customerId("CUST-001")
                .selfieUrl("https://selfie.example.com/1.jpg")
                .idPhotoUrl("https://id.example.com/1.jpg")
                .build();
    }

    @Test
    void should_parse_success_response() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/face-match", 200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":92,"
                            + "\"similarity_score\":92.5"
                            + "}"
            );

            BiometricServiceClient client = new BiometricServiceClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            FaceMatchResponse response = client.faceMatch(sampleRequest());

            assertEquals("PASS", response.getStatus());
            assertEquals(92, response.getConfidence());
            assertEquals(92.5, response.getSimilarityScore(), 0.0001);
        }
    }

    @Test
    void should_throw_on_500_errors() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/face-match", 500,
                    "{"
                            + "\"error\":\"internal\""
                            + "}"
            );

            BiometricServiceClient client = new BiometricServiceClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.faceMatch(sampleRequest()));
            assertTrue(ex.getMessage().contains("HTTP 500"));
        }
    }

    @Test
    void should_timeout_when_server_is_slow() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJsonWithDelay("/api/v1/face-match", 200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":92,"
                            + "\"similarity_score\":92.5"
                            + "}",
                    300
            );

            BiometricServiceClient client = new BiometricServiceClient(
                    mock.baseUrl(),
                    Duration.ofMillis(100),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.faceMatch(sampleRequest()));
            assertTrue(ex.getMessage().toLowerCase().contains("timed out"));
        }
    }

    @Test
    void should_rate_limit_after_10_requests_in_window() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/face-match", 200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":92,"
                            + "\"similarity_score\":92.5"
                            + "}"
            );

            // deterministic clock to avoid waiting 60 seconds
            class FakeClock implements FixedWindowRateLimiter.Clock {
                long now;
                @Override public long nowMillis() { return now; }
            }
            FakeClock clock = new FakeClock();
            FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(10, Duration.ofMinutes(1), clock);

            BiometricServiceClient client = new BiometricServiceClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(1),
                    limiter
            );

            for (int i = 0; i < 10; i++) {
                FaceMatchResponse r = client.faceMatch(sampleRequest());
                assertEquals("PASS", r.getStatus());
            }

            RuntimeException ex = assertThrows(RuntimeException.class, () -> client.faceMatch(sampleRequest()));
            assertTrue(ex.getMessage().toLowerCase().contains("rate limit"));
        }
    }
}
