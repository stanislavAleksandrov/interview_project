package org.example.integration;

// =======================================
// 2) Client (timeout 8s, rate limit 10/min)
// =======================================


import org.example.integration.dto.FaceMatchRequest;
import org.example.integration.dto.FaceMatchResponse;

import java.time.Duration;

public final class BiometricServiceClient {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(8);

    private final String baseUrl;
    private final KycHttpClient httpClient;
    private final FixedWindowRateLimiter limiter;

    public BiometricServiceClient(String baseUrl) {
        this(baseUrl, DEFAULT_TIMEOUT,
                new FixedWindowRateLimiter(10, Duration.ofMinutes(1), new FixedWindowRateLimiter.SystemClock()));
    }

    // test-friendly constructor
    public BiometricServiceClient(String baseUrl, Duration timeout, FixedWindowRateLimiter limiter) {
        this.baseUrl = baseUrl;
        this.httpClient = new KycHttpClient(timeout);
        this.limiter = limiter;
    }

    public FaceMatchResponse faceMatch(FaceMatchRequest request) {
        if (!limiter.tryAcquire()) {
            throw new RuntimeException("Rate limit exceeded for Biometric Face Match: 10 req/min");
        }
        return httpClient.postJson(
                baseUrl + "/api/v1/face-match",
                request,
                FaceMatchResponse.class
        );
    }
}
