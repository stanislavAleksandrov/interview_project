package org.example.integration;


import org.example.integration.dto.DocumentVerificationRequest;
import org.example.integration.dto.DocumentVerificationResponse;

import java.time.Duration;
import java.util.Optional;

public final class DocumentVerificationClient {

    private static final Duration DEFAUT_TIMEOUT = Duration.ofSeconds(5);

    private final KycHttpClient httpClient;
    private final String baseUrl;
    private final FixedWindowRateLimiter limiter;


    public DocumentVerificationClient(String baseUrl, Optional<Duration> timeout) {
        this.baseUrl = baseUrl;
        this.httpClient = new KycHttpClient(timeout.orElse(DEFAUT_TIMEOUT));
        this.limiter = new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock());


    }

    // test-friendly constructor
    public DocumentVerificationClient(String baseUrl, Optional<Duration> timeout, FixedWindowRateLimiter limiter) {
        this.baseUrl = baseUrl;
        this.httpClient = new KycHttpClient(timeout.orElse(DEFAUT_TIMEOUT));
        this.limiter = limiter;
    }

    public DocumentVerificationResponse verify(DocumentVerificationRequest request) {
        if (!limiter.tryAcquire()) {
            throw new RuntimeException("Rate limit exceeded for Document Verification: 10 req/min");
        }
        return httpClient.postJson(
                baseUrl + "/api/v1/verify-document",
                request,
                DocumentVerificationResponse.class
        );
    }
}

