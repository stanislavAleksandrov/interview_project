package org.example.integration;

import org.example.MockHttpServer;
import org.example.integration.dto.DocumentVerificationRequest;
import org.example.integration.dto.DocumentVerificationResponse;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DocumentVerificationClientTest {

    @Test
    void should_verify_document_successfully() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson(
                    "/api/v1/verify-document",
                    200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":95,"
                            + "\"reasons\":[]"
                            + "}"
            );

            DocumentVerificationClient client =
                    new DocumentVerificationClient(mock.baseUrl(), Optional.empty());

            DocumentVerificationResponse response =
                    client.verify(DocumentVerificationRequest.builder()
                            .customerId("CUST-001")
                            .documentType("PASSPORT")
                            .documentNumber("P12345678")
                            .expiryDate(LocalDate.of(2027, 12, 31))
                            .documentImageUrl("https://img.example.com/doc.png")
                            .build());

            assertEquals("PASS", response.getStatus());
            assertEquals(95, response.getConfidence());
            assertTrue(response.getReasons().isEmpty());
        }
    }

    @Test
    void should_handle_500_error() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson(
                    "/api/v1/verify-document",
                    500,
                    "{"
                            + "\"error\":\"internal\""
                            + "}"
            );

            DocumentVerificationClient client =
                    new DocumentVerificationClient(mock.baseUrl(), Optional.empty());

            RuntimeException ex = assertThrows(
                    RuntimeException.class,
                    () -> client.verify(DocumentVerificationRequest.builder()
                            .customerId("CUST-001")
                            .documentType("PASSPORT")
                            .documentNumber("P12345678")
                            .expiryDate(LocalDate.of(2027, 12, 31))
                            .documentImageUrl("https://...")
                            .build())
            );

            assertTrue(ex.getMessage().contains("HTTP"));
        }
    }

    @Test
    void should_fail_on_timeout() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJsonWithDelay(
                    "/api/v1/verify-document",
                    200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":95,"
                            + "\"reasons\":[]"
                            + "}",
                    300 // server sleeps 300ms
            );

            DocumentVerificationClient client =
                    new DocumentVerificationClient(mock.baseUrl(), Optional.of(Duration.ofMillis(100))); // client timeout 100ms

            DocumentVerificationRequest req = DocumentVerificationRequest.builder()
                    .customerId("CUST-001")
                    .documentType("PASSPORT")
                    .documentNumber("P12345678")
                    .expiryDate(LocalDate.of(2027, 12, 31))
                    .documentImageUrl("https://...")
                    .build();

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.verify(req));
            assertTrue(ex.getMessage().toLowerCase().contains("timed out"));
        }
    }

    @Test
    void should_limit_requests_within_window() {
        FakeClock clock = new FakeClock();
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(10, Duration.ofSeconds(1), clock);

        for (int i = 0; i < 10; i++) {
            assertTrue(limiter.tryAcquire(), "should allow " + (i + 1));
        }
        assertFalse(limiter.tryAcquire(), "11th should be blocked");
    }

    @Test
    void should_reset_after_window_passes() {
        FakeClock clock = new FakeClock();
        FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(10, Duration.ofSeconds(1), clock);

        for (int i = 0; i < 10; i++) assertTrue(limiter.tryAcquire());
        assertFalse(limiter.tryAcquire());

        clock.advance(1000); // move past window
        assertTrue(limiter.tryAcquire(), "should allow after reset");
    }

    static final class FakeClock implements FixedWindowRateLimiter.Clock {
        long now;
        @Override public long nowMillis() { return now; }
        void advance(long ms) { now += ms; }
    }
}
