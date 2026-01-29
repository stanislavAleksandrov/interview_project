package org.example.integration;

import org.example.integration.dto.SanctionsCheckRequest;
import org.example.integration.dto.SanctionsCheckResponse;

import java.time.Duration;

public final class SanctionsScreeningClient {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(3);

    private final String baseUrl;
    private final KycHttpClient httpClient;
    private final FixedWindowRateLimiter limiter;

    public SanctionsScreeningClient(String baseUrl) {
        this(baseUrl, DEFAULT_TIMEOUT,
                new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock()));
    }

    // test-friendly
    public SanctionsScreeningClient(String baseUrl, Duration timeout, FixedWindowRateLimiter limiter) {
        this.baseUrl = baseUrl;
        this.httpClient = new KycHttpClient(timeout);
        this.limiter = limiter;
    }

    public SanctionsCheckResponse checkSanctions(SanctionsCheckRequest request) {
        if (!limiter.tryAcquire()) {
            throw new RuntimeException("Rate limit exceeded for Sanctions Screening: 10 req/min");
        }
        return httpClient.postJson(
                baseUrl + "/api/v1/check-sanctions",
                request,
                SanctionsCheckResponse.class
        );
    }
}
