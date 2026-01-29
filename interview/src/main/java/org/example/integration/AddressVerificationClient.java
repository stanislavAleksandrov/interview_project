package org.example.integration;

import org.example.integration.dto.AddressVerificationRequest;
import org.example.integration.dto.AddressVerificationResponse;

import java.time.Duration;

public final class AddressVerificationClient {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(5);

    private final String baseUrl;
    private final KycHttpClient httpClient;
    private final FixedWindowRateLimiter limiter;

    public AddressVerificationClient(String baseUrl) {
        this(baseUrl, DEFAULT_TIMEOUT,
                new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock()));
    }

    // test-friendly
    public AddressVerificationClient(String baseUrl, Duration timeout, FixedWindowRateLimiter limiter) {
        this.baseUrl = baseUrl;
        this.httpClient = new KycHttpClient(timeout);
        this.limiter = limiter;
    }

    public AddressVerificationResponse verify(AddressVerificationRequest request) {
        if (!limiter.tryAcquire()) {
            throw new RuntimeException("Rate limit exceeded for Address Verification: 10 req/min");
        }
        return httpClient.postJson(
                baseUrl + "/api/v1/verify-address",
                request,
                AddressVerificationResponse.class
        );
    }
}
