package org.example.integration;



import org.example.MockHttpServer;
import org.example.integration.dto.SanctionsCheckRequest;
import org.example.integration.dto.SanctionsCheckResponse;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SanctionsScreeningClientTest {

    private static SanctionsCheckRequest sampleRequest() {
        return SanctionsCheckRequest.builder()
                .customerId("CUST-001")
                .fullName("Jane Doe")
                .dateOfBirth(LocalDate.of(1990, 5, 15))
                .nationality("US")
                .build();
    }

    @Test
    void should_parse_clear_response() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/check-sanctions", 200,
                    "{"
                            + "\"status\":\"CLEAR\","
                            + "\"match_count\":0,"
                            + "\"matches\":[]"
                            + "}"
            );

            SanctionsScreeningClient client = new SanctionsScreeningClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            SanctionsCheckResponse resp = client.checkSanctions(sampleRequest());

            assertEquals("CLEAR", resp.getStatus());
            assertEquals(0, resp.getMatchCount());
            assertNotNull(resp.getMatches());
            assertTrue(resp.getMatches().isEmpty());
        }
    }

    @Test
    void should_parse_hit_response_with_matches() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/check-sanctions", 200,
                    "{"
                            + "\"status\":\"HIT\","
                            + "\"match_count\":2,"
                            + "\"matches\":["
                            +   "{"
                            +     "\"name\":\"Jane Doe\","
                            +     "\"source\":\"OFAC\","
                            +     "\"score\":0.92,"
                            +     "\"reason\":\"Possible match\""
                            +   "},"
                            +   "{"
                            +     "\"name\":\"Jane A. Doe\","
                            +     "\"source\":\"UN\","
                            +     "\"score\":0.81,"
                            +     "\"reason\":\"Name similarity\""
                            +   "}"
                            + "]"
                            + "}"
            );

            SanctionsScreeningClient client = new SanctionsScreeningClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            SanctionsCheckResponse resp = client.checkSanctions(sampleRequest());

            assertEquals("HIT", resp.getStatus());
            assertEquals(2, resp.getMatchCount());
            assertNotNull(resp.getMatches());
            assertEquals(2, resp.getMatches().size());
            assertEquals("OFAC", resp.getMatches().get(0).getSource());
        }
    }

    @Test
    void should_throw_on_500_errors() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/check-sanctions", 500,
                    "{"
                            + "\"error\":\"internal\""
                            + "}"
            );

            SanctionsScreeningClient client = new SanctionsScreeningClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(2),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.checkSanctions(sampleRequest()));
            assertTrue(ex.getMessage().contains("HTTP 500"));
        }
    }

    @Test
    void should_timeout_when_server_is_slow() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJsonWithDelay("/api/v1/check-sanctions", 200,
                    "{"
                            + "\"status\":\"CLEAR\","
                            + "\"match_count\":0,"
                            + "\"matches\":[]"
                            + "}",
                    300
            );

            // timeout 100ms < 300ms delay -> should timeout
            SanctionsScreeningClient client = new SanctionsScreeningClient(
                    mock.baseUrl(),
                    Duration.ofMillis(100),
                    new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock())
            );

            HttpClientException ex = assertThrows(HttpClientException.class, () -> client.checkSanctions(sampleRequest()));
            assertTrue(ex.getMessage().toLowerCase().contains("timed out"));
        }
    }

    @Test
    void should_rate_limit_after_10_requests_in_window() throws Exception {
        try (MockHttpServer mock = MockHttpServer.start()) {

            mock.stubJson("/api/v1/check-sanctions", 200,
                    "{"
                            + "\"status\":\"CLEAR\","
                            + "\"match_count\":0,"
                            + "\"matches\":[]"
                            + "}"
            );

            class FakeClock implements FixedWindowRateLimiter.Clock {
                long now;
                @Override public long nowMillis() { return now; }
            }
            FakeClock clock = new FakeClock();
            FixedWindowRateLimiter limiter = new FixedWindowRateLimiter(10, Duration.ofMinutes(1), clock);

            SanctionsScreeningClient client = new SanctionsScreeningClient(
                    mock.baseUrl(),
                    Duration.ofSeconds(1),
                    limiter
            );

            for (int i = 0; i < 10; i++) {
                SanctionsCheckResponse r = client.checkSanctions(sampleRequest());
                assertEquals("CLEAR", r.getStatus());
            }

            RuntimeException ex = assertThrows(RuntimeException.class, () -> client.checkSanctions(sampleRequest()));
            assertTrue(ex.getMessage().toLowerCase().contains("rate limit"));
        }
    }
}
