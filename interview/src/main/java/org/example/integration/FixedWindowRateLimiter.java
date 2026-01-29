package org.example.integration;

import java.time.Duration;

public final class FixedWindowRateLimiter {

    public interface Clock {
        long nowMillis();
    }

    public static final class SystemClock implements Clock {
        @Override public long nowMillis() { return System.currentTimeMillis(); }
    }

    private final int limit;
    private final long windowMillis;
    private final Clock clock;

    private long windowStartMillis;
    private int used;

    public FixedWindowRateLimiter(int limit, Duration window, Clock clock) {
        if (limit <= 0) throw new IllegalArgumentException("limit must be > 0");
        this.limit = limit;
        this.windowMillis = window.toMillis();
        this.clock = clock;

        this.windowStartMillis = clock.nowMillis();
        this.used = 0;
    }

    /** @return true if allowed, false if rate-limited */
    public synchronized boolean tryAcquire() {
        long now = clock.nowMillis();
        if (now - windowStartMillis >= windowMillis) {
            windowStartMillis = now;
            used = 0;
        }
        if (used >= limit) return false;
        used++;
        return true;
    }
}

