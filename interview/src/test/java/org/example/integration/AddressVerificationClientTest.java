package org.example.integration;


import org.example.MockHttpServer;
import org.example.integration.dto.AddressVerificationRequest;
import org.example.integration.dto.AddressVerificationResponse;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AddressVerificationClientTest {

    private static AddressVerificationRequest sampleRequest() {
        return AddressVerificationRequest.builder()
                .customerId("CUST-001")
                .address("123 Main St, Springfield, IL 62701")
                .proofType("UTILITY_BILL")
                .proofDate(LocalDate.of(2025, 12, 15))
                .proofUrl("https://proof.example.com/bill.pdf")
                .build();
    }

    @Test
    void should_parse_success_response() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/verify-address", 200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":88,"
                            + "\"reasons\":[]"
                            + "}"
            );

            AddressVerificationClient client = new AddressVerificationClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            AddressVerificationResponse response = client.verify(sampleRequest());

            assertEquals("PASS", response.getStatus());
            assertEquals(88, response.getConfidence());
            assertTrue(response.getReasons().isEmpty());
        }
    }

    @Test
    void should_throw_on_500_errors() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/verify-address", 500,
                    "{"
                            + "\"error\":\"internal\""
                            + "}"
            );

            AddressVerificationClient client = new AddressVerificationClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.verify(sampleRequest()));
            assertTrue(ex.getMessage().contains("HTTP 500"));
        }
    }

    @Test
    void should_timeout_when_server_is_slow() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJsonWithDelay("/api/v1/verify-address", 200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":88,"
                            + "\"reasons\":[]"
                            + "}",
                    300
            );

            AddressVerificationClient client = new AddressVerificationClient(
                    mock.baseUrl(),
                    Duration.ofMillis(100),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.verify(sampleRequest()));
            assertTrue(ex.getMessage().toLowerCase().contains("timed out"));
        }
    }

    @Test
    void should_rate_limit_after_10_requests_in_window() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/verify-address", 200,
                    "{"
                            + "\"status\":\"PASS\","
                            + "\"confidence\":88,"
                            + "\"reasons\":[]"
                            + "}"
            );

            class FakeClock implements FixedWindowRateLimiter.Clock {
                long now;
                @Override public long nowMillis() { return now; }
            }
            FakeClock clock = new FakeClock();
            FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(10, Duration.ofMinutes(1), clock);

            AddressVerificationClient client = new AddressVerificationClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(1),
                    limiter
            );

            for (int i = 0; i < 10; i++) {
                AddressVerificationResponse r = client.verify(sampleRequest());
                assertEquals("PASS", r.getStatus());
            }

            RuntimeException ex = assertThrows(RuntimeException.class, () -> client.verify(sampleRequest()));
            assertTrue(ex.getMessage().toLowerCase().contains("rate limit"));
        }
    }
}
